import hashlib
import tempfile
import unittest
import zipfile
from pathlib import Path

from arm64_libraries import resources as arm64_resources
from package_intro import LIMIT, MP4, check_runtime, package, verify_media, write_media


class IntroPackagingTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.dir = Path(tmp.name)
        self.jar = self.dir / "packaged.jar"
        self.source = self.dir / "movie.mp4"
        self.source.write_bytes(bytes(range(256)) * 300)

    def test_seekable_range_hash_and_metadata(self):
        with zipfile.ZipFile(self.jar, "w") as jar:
            jar.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\r\n\r\n")
            fields = write_media(jar, self.jar, self.source, {"width": 3840})
        verify_media(self.jar, self.source, fields)
        with self.jar.open("rb") as raw:
            raw.seek(fields["data_offset"])
            self.assertEqual(self.source.read_bytes(), raw.read(fields["size"]))
        self.assertEqual(hashlib.sha256(self.source.read_bytes()).hexdigest(), fields["sha256"])
        self.source.write_bytes(b"x" * fields["size"])
        with self.assertRaisesRegex(ValueError, "SHA-256"):
            verify_media(self.jar, self.source, fields)

    def test_over_limit_source_rejected_before_decoder_work(self):
        with self.source.open("r+b") as out:
            out.truncate(LIMIT)
        with self.assertRaisesRegex(ValueError, "cannot fit"):
            package(None, None, str(self.source), "ffprobe", self.jar, [])

    def test_arm64_requires_exact_pinned_libraries(self):
        with self.assertRaisesRegex(ValueError, "Missing pinned ARM64"):
            list(arm64_resources([]))
        path = self.dir / "libva2.deb"
        path.write_bytes(b"unverified binary")
        with self.assertRaisesRegex(ValueError, "Unpinned"):
            list(arm64_resources([path]))

    def test_decoder_and_video_are_excluded_from_main(self):
        for name in (MP4, "org/bytedeco/javacpp/Loader.class", "net/goui/cosmicvideos/Mod.class"):
            with self.subTest(name=name):
                with zipfile.ZipFile(self.jar, "w") as jar:
                    jar.writestr(name, b"")
                with self.assertRaisesRegex(ValueError, "in main runtime"):
                    check_runtime(self.jar)

    def test_fixture_cannot_overwrite_release(self):
        with self.assertRaisesRegex(ValueError, "Fixture output"):
            package(None, None, str(self.source), "ffprobe", self.jar, [], fixture=True)


if __name__ == "__main__":
    unittest.main()
