package net.goui.cosmicvideos.client;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sound.sampled.SourceDataLine;

/** Runs against the same shaded native libraries as the shipped player. No Minecraft, GPU or speakers required. */
public final class IntroDecoderChecks {
    public static void main(String[] args) throws Exception {
        if (!VideoViewport.fit(3840, 2160, 16.0 / 9).equals(new VideoViewport(0, 0, 3840, 2160))
                || !VideoViewport.fit(1920, 1200, 16.0 / 9).equals(new VideoViewport(0, 60, 1920, 1080))
                || !VideoViewport.fit(2560, 1080, 16.0 / 9).equals(new VideoViewport(320, 0, 1920, 1080))
                || !VideoViewport.fit(540, 960, 16.0 / 9).equals(new VideoViewport(0, 328, 540, 304))) {
            throw new AssertionError("Aspect-preserving fullscreen and windowed viewport geometry");
        }
        String input = PackedIntro.input(Path.of(args[0]));
        var frames = new AtomicInteger();
        var sound = new SimulatedSpeakers();
        try (var player = new MediaPlayback(() -> input, (pixels, w, h, stride, aspect) -> {
            if (w <= 0 || h <= 0 || stride < w * 4 || pixels.remaining() < (long) stride * h) {
                throw new IllegalStateException("Invalid RGBA frame from decoder");
            }
            frames.incrementAndGet();
        }, sound::open, 1)) {
            awaitFinished(player);
            if (frames.get() < 2 || !sound.hasSignal || !sound.released) {
                throw new AssertionError("Fixture must decode multiple frames and audible PCM to natural completion");
            }
        }
        var interrupted = new SimulatedSpeakers();
        try (var player = new MediaPlayback(() -> input, (p, w, h, s, a) -> {}, interrupted::open, 1)) {
            if (!interrupted.audible.await(20, TimeUnit.SECONDS)) {
                player.check();
                throw new AssertionError("No PCM to interrupt");
            }
            player.close();
            player.close();
            if (!interrupted.stopped || !interrupted.flushed) throw new AssertionError("Skip left queued audio");
        }
        String missing = input + ".missing";
        boolean failed = false;
        try (var player = new MediaPlayback(() -> missing, (p, w, h, s, a) -> {}, sound::open, 1)) {
            try {
                awaitFinished(player);
            } catch (IllegalStateException expected) {
                failed = true;
            }
        }
        if (!failed) throw new AssertionError("Unreadable input should reach the playback-error flow");
        System.out.println("Decoded " + frames + " video frames and " + sound.written + " PCM frames; finished, skipped and failed as expected.");
    }

    private static void awaitFinished(MediaPlayback player) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (!player.finished()) {
            if (System.nanoTime() >= deadline) throw new IOException("Decoder timed out");
            Thread.sleep(5);
        }
    }

    /** A bounded PCM device with a real-time play head and the same back pressure as a SourceDataLine. */
    private static final class SimulatedSpeakers {
        private static final int CAPACITY = 48_000 / 5;
        private final CountDownLatch audible = new CountDownLatch(1);
        private long started;
        private long written;
        private boolean hasSignal;
        private volatile boolean stopped;
        private volatile boolean flushed;
        private volatile boolean released;

        SourceDataLine open() {
            return (SourceDataLine) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[] { SourceDataLine.class }, this::call);
        }

        private synchronized Object call(Object proxy, Method method, Object[] args) {
            long played = started == 0 ? 0 : Math.min(written, (System.nanoTime() - started) * 48_000 / 1_000_000_000);
            return switch (method.getName()) {
                case "start" -> { started = System.nanoTime(); yield null; }
                case "write" -> {
                    byte[] pcm = (byte[]) args[0];
                    int begin = (int) args[1];
                    int count = (int) args[2];
                    for (int i = begin; i < begin + count && !hasSignal; i++) hasSignal = pcm[i] != 0;
                    written += count / 4;
                    if (hasSignal) audible.countDown();
                    yield count;
                }
                case "available" -> (int) ((CAPACITY - (written - played)) * 4);
                case "getBufferSize" -> CAPACITY * 4;
                case "getLongFramePosition" -> played;
                case "stop" -> { stopped = true; yield null; }
                case "flush" -> { flushed = true; yield null; }
                case "close" -> { released = true; yield null; }
                default -> throw new UnsupportedOperationException(method.getName());
            };
        }
    }
}
