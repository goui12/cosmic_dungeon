"""Make a smaller client copy of the verified intro. The source is never opened for writing."""
import json
import subprocess
from fractions import Fraction

# Maximum video bitrate in kbit/s. Each attempt encodes from the original.
PROFILES = {720: 3200, 540: 2000, 480: 1400, 360: 850}


def probe(path):
    info = json.loads(subprocess.check_output([
        'ffprobe', '-v', 'error', '-show_format', '-show_streams', '-of', 'json', str(path)]))
    [video] = [s for s in info['streams'] if s['codec_type'] == 'video']
    [audio] = [s for s in info['streams'] if s['codec_type'] == 'audio']
    return dict(width=video['width'], height=video['height'], fps=video['avg_frame_rate'],
                frames=int(video['nb_frames']), aspect=video['display_aspect_ratio'],
                duration=float(info['format']['duration']), audio_codec=audio['codec_name'],
                sample_rate=int(audio['sample_rate']), channels=audio['channels'],
                video_codec=video['codec_name'], bytes=path.stat().st_size)


def audio_hash(path):
    return subprocess.check_output(['ffmpeg', '-nostdin', '-v', 'error', '-i', str(path), '-map',
                                    '0:a:0', '-c:a', 'copy', '-f', 'hash', '-hash', 'sha256', '-'],
                                   text=True).strip()


def validate(original, copy, height):
    if height not in PROFILES or height >= original['height'] or copy['height'] != height:
        raise ValueError('Unsupported distribution size or upscaling')
    if copy['bytes'] >= original['bytes'] or copy['video_codec'] != 'h264':
        raise ValueError('Expected a smaller H.264 distribution copy')
    for key in ('frames', 'aspect', 'audio_codec', 'sample_rate', 'channels'):
        if original[key] != copy[key]:
            raise ValueError(f'Changed {key} during transcode')
    if (Fraction(original['fps']) != Fraction(copy['fps'])
            or abs(original['duration'] - copy['duration']) > 1 / float(Fraction(original['fps']))):
        raise ValueError('Frame rate or duration changed')


def encode(source, output, height):
    original = probe(source)
    if height not in PROFILES or height >= original['height']:
        raise ValueError('Refusing unsupported output or upscaling')
    rate = PROFILES[height]
    subprocess.run(['ffmpeg', '-nostdin', '-v', 'error', '-xerror', '-n', '-threads', '4', '-i', str(source),
                    '-map', '0:v:0', '-map', '0:a:0', '-filter_threads', '2', '-vf', f'scale=-2:{height}:flags=lanczos',
                    '-c:v', 'libx264', '-threads', '4', '-preset', 'fast', '-crf', '20', '-pix_fmt', 'yuv420p',
                    '-maxrate', f'{rate}k', '-bufsize', f'{rate * 2}k', '-c:a', 'copy', '-movflags', '+faststart',
                    str(output)], check=True)
    copy = probe(output)
    validate(original, copy, height)
    audio = audio_hash(source)
    if not audio.startswith('SHA256=') or audio != audio_hash(output):
        raise ValueError('Audio packets changed')
    subprocess.run(['ffmpeg', '-nostdin', '-v', 'error', '-xerror', '-threads', '4', '-i', str(output),
                    '-map', '0:v:0', '-map', '0:a:0', '-f', 'null', '-'], check=True)
    return dict(original=original, distribution=copy, audio=audio, full_decode=True)
