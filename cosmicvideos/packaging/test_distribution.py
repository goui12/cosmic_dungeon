import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

from distribution import PROFILES, encode, validate
from package_intro import probe_media


class DistributionTests(unittest.TestCase):
    def test_no_upscaling_larger_file_or_changed_streams(self):
        input_stream = dict(width=3840, height=2160, bytes=5000, video_codec='h264', audio_codec='aac',
                            duration=2.0, fps='30/1', frames=60, channels=2, sample_rate=48000, aspect='16:9')
        copy = dict(input_stream, width=1280, height=720, bytes=500)
        validate(input_stream, copy, 720)
        with self.assertRaises(ValueError):
            validate(copy, copy, 720)
        for change in (dict(height=480), dict(bytes=5001), dict(audio_codec='opus'), dict(channels=1),
                       dict(sample_rate=44100), dict(fps='25/1'), dict(frames=59),
                       dict(aspect='4:3'), dict(duration=2.1)):
            with self.assertRaises(ValueError):
                validate(input_stream, dict(copy, **change), 720)

    @unittest.skipUnless(shutil.which('ffmpeg') and shutil.which('ffprobe'), 'media tools unavailable')
    def test_encode_to_all_allowed_profiles_preserves_audio_and_decodes(self):
        with tempfile.TemporaryDirectory() as temp:
            source = Path(temp) / 'source.mp4'
            subprocess.run(['ffmpeg', '-nostdin', '-v', 'error', '-f', 'lavfi', '-i',
                            'testsrc2=size=1920x1080:rate=30', '-f', 'lavfi', '-i', 'sine=sample_rate=48000',
                            '-t', '0.5', '-c:v', 'libx264', '-threads', '2', '-preset', 'ultrafast',
                            '-c:a', 'aac', str(source)], check=True)
            master = source.read_bytes()
            for profile in PROFILES:
                target = Path(temp) / f'{profile}.mp4'
                checks = encode(source, target, profile)
                self.assertTrue(checks['full_decode'])
                self.assertEqual(probe_media(target, 'ffprobe', distribution_height=profile)['height'], profile)
                with self.assertRaises(ValueError):
                    probe_media(target, 'ffprobe')
            self.assertEqual(source.read_bytes(), master)
