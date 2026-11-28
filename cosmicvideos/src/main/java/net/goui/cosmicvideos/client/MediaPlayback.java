package net.goui.cosmicvideos.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.FrameGrabber;
import static org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_RGBA;

/** One decoder per track keeps slow video frames from starving the speakers. Both seek into the same local file. */
final class MediaPlayback implements AutoCloseable {
    interface VideoOutput {
        void frame(ByteBuffer rgba, int width, int height, int rowStride, double pixelAspect);
    }

    private static final int RATE = 48_000;
    private static final int BYTES_PER_SAMPLE_FRAME = 4; // stereo, signed 16-bit PCM
    private static final int UNSELECTED_TRACK = Integer.MAX_VALUE;
    private static final long UNSET = Long.MIN_VALUE;
    private final VideoOutput output;
    private final Callable<SourceDataLine> speakers;
    private final float volume;
    private final Thread videoWorker;
    private final Thread audioWorker;
    private String input;
    private volatile boolean closed;
    private volatile Throwable failure;
    private volatile boolean videoEnded;
    private volatile boolean audioEnded;
    private long videoStart = UNSET;
    private long audioStart = UNSET;
    private long referenceMicros;
    private long referenceNanos;
    private SourceDataLine activeLine;

    MediaPlayback(Callable<String> source, VideoOutput output, Callable<SourceDataLine> speakers, float volume) {
        this.output = output;
        this.speakers = speakers;
        this.volume = Math.clamp(volume, 0F, 1F);
        audioWorker = Thread.ofPlatform().daemon().name("CosmicVideos audio").unstarted(() -> {
            try {
                playAudio();
                audioEnded = true;
            } catch (Exception | LinkageError | OutOfMemoryError error) {
                fail(error);
            }
        });
        videoWorker = Thread.ofPlatform().daemon().name("CosmicVideos video").unstarted(() -> {
            try {
                input = source.call();
                requireActive();
                Arm64DecoderSupport.prepare();
                requireActive();
                audioWorker.start();
                playVideo();
                videoEnded = true;
            } catch (Exception | LinkageError | OutOfMemoryError error) {
                fail(error);
            }
        });
        videoWorker.start();
    }

    static SourceDataLine openSpeakers() throws LineUnavailableException {
        var format = new AudioFormat(RATE, 16, 2, true, false);
        var line = AudioSystem.getSourceDataLine(format);
        try {
            line.open(format, RATE / 5 * BYTES_PER_SAMPLE_FRAME);
            return line;
        } catch (LineUnavailableException | RuntimeException e) {
            line.close();
            throw e;
        }
    }

    private FFmpegFrameGrabber decoder() {
        var grabber = new FFmpegFrameGrabber(input);
        grabber.setFormat("mov");
        grabber.setOption("protocol_whitelist", "file,subfile");
        return grabber;
    }

    private void playVideo() throws Exception {
        try (var video = decoder()) {
            video.setAudioStream(UNSELECTED_TRACK);
            video.setVideoOption("threads", "4");
            video.setPixelFormat(AV_PIX_FMT_RGBA);
            video.start();
            Frame frame = video.grabImage();
            if (frame == null) throw new IOException("The intro contains no decodable video frames");
            ready(true, frame.timestamp);
            double aspect = video.getAspectRatio();
            double fps = video.getFrameRate();
            long frameLength = Double.isFinite(fps) && fps >= 1 ? Math.round(1_000_000 / fps) : 40_000;
            long last;
            do {
                last = frame.timestamp;
                awaitTime(last);
                output.frame((ByteBuffer) frame.image[0], frame.imageWidth, frame.imageHeight, frame.imageStride, aspect);
                requireActive();
            } while ((frame = video.grabImage()) != null);
            awaitTime(last + frameLength);
        }
    }

    private void playAudio() throws Exception {
        try (var audio = decoder()) {
            audio.setVideoStream(UNSELECTED_TRACK);
            audio.setAudioOption("threads", "1");
            audio.setSampleMode(FrameGrabber.SampleMode.SHORT);
            audio.setAudioChannels(2);
            audio.setSampleRate(RATE);
            audio.start();
            Frame frame = audio.grabSamples();
            if (frame == null) throw new IOException("The intro contains no decodable audio");
            long first = frame.timestamp;
            requireActive();
            try (var line = speakers.call()) {
                ready(false, first);
                awaitTime(first);
                startLine(line);
                try {
                    writeTrack(audio, line, frame, first);
                } finally {
                    releaseLine(line);
                }
            }
        }
    }

    private void writeTrack(FFmpegFrameGrabber audio, SourceDataLine line, Frame frame, long first) throws Exception {
        byte[] pcm = new byte[8192];
        byte[] silence = new byte[8192];
        long writtenFrames = 0;
        do {
            requireActive();
            var samples = (ShortBuffer) frame.samples[0];
            long expected = Math.round((frame.timestamp - first) * (RATE / 1_000_000.0));
            // MP4 edit lists and discontinuities can introduce a lead-in or gaps between sample blocks.
            long difference = expected - writtenFrames;
            if (difference > RATE / 500) {
                while (difference > 0) {
                    int frames = (int) Math.min(difference, silence.length / BYTES_PER_SAMPLE_FRAME);
                    write(line, silence, frames * BYTES_PER_SAMPLE_FRAME);
                    difference -= frames;
                    writtenFrames += frames;
                }
            } else if (difference < -RATE / 500) {
                int skip = (int) Math.min(-difference, samples.remaining() / 2L);
                samples.position(samples.position() + skip * 2);
            }
            while (samples.hasRemaining()) {
                int count = Math.min(samples.remaining(), pcm.length / 2);
                if ((count & 1) != 0) throw new IOException("Invalid stereo sample frame");
                for (int i = 0; i < count; i++) {
                    int value = Math.round(samples.get() * volume);
                    pcm[2 * i] = (byte) value;
                    pcm[2 * i + 1] = (byte) (value >> 8);
                }
                write(line, pcm, count * 2);
                writtenFrames += count / 2;
            }
        } while ((frame = audio.grabSamples()) != null);
        long timeout = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (line.getLongFramePosition() < writtenFrames && line.available() < line.getBufferSize()) {
            awaitDevice(timeout);
        }
    }

    private void write(SourceDataLine line, byte[] bytes, int length) throws Exception {
        int position = 0;
        long timeout = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (position < length) {
            requireActive();
            int capacity = Math.min(length - position, line.available());
            capacity -= capacity % BYTES_PER_SAMPLE_FRAME;
            int count = capacity == 0 ? 0 : line.write(bytes, position, capacity);
            if (count == 0) {
                awaitDevice(timeout);
            } else {
                position += count;
                timeout = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            }
        }
    }

    private void awaitDevice(long timeout) throws Exception {
        requireActive();
        if (System.nanoTime() >= timeout) throw new IOException("The audio device stopped responding");
        Thread.sleep(3);
    }

    private synchronized void ready(boolean video, long timestamp) throws InterruptedException {
        requireActive();
        if (video) videoStart = timestamp;
        else audioStart = timestamp;
        if (videoStart != UNSET && audioStart != UNSET) {
            referenceMicros = Math.min(audioStart, videoStart);
            referenceNanos = System.nanoTime();
            notifyAll();
        }
        while (videoStart == UNSET || audioStart == UNSET) {
            requireActive();
            wait();
        }
        requireActive();
    }

    private synchronized void startLine(SourceDataLine line) throws InterruptedException {
        requireActive();
        line.start();
        activeLine = line;
    }

    private synchronized long nowMicros() {
        if (activeLine != null) return audioStart + activeLine.getLongFramePosition() * 1_000_000 / RATE;
        return referenceMicros + TimeUnit.NANOSECONDS.toMicros(System.nanoTime() - referenceNanos);
    }

    private synchronized void releaseLine(SourceDataLine line) {
        if (line == activeLine) {
            referenceMicros = nowMicros();
            referenceNanos = System.nanoTime();
            activeLine = null;
        }
    }

    private void awaitTime(long timestamp) throws InterruptedException {
        requireActive();
        long remaining;
        while ((remaining = timestamp - nowMicros()) > 0) {
            TimeUnit.MICROSECONDS.sleep(Math.min(remaining, 5_000));
            requireActive();
        }
    }

    private void requireActive() throws InterruptedException {
        if (closed || failure != null || Thread.currentThread().isInterrupted()) throw new InterruptedException();
    }

    private synchronized void fail(Throwable cause) {
        if (!closed && failure == null) {
            failure = cause;
            cancel();
        }
    }

    void check() {
        if (failure != null) throw new IllegalStateException("CosmicVideos could not play the introduction", failure);
    }

    boolean finished() {
        check();
        return videoEnded && audioEnded;
    }

    @Override
    public synchronized void close() {
        if (!closed) {
            closed = true;
            cancel();
        }
    }

    private void cancel() {
        videoWorker.interrupt();
        audioWorker.interrupt();
        notifyAll();
        if (activeLine != null) {
            activeLine.stop();
            activeLine.flush();
        }
    }
}
