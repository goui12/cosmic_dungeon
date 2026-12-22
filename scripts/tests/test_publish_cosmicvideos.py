import hashlib
from email import policy
from email.parser import BytesParser
from http.server import BaseHTTPRequestHandler, HTTPServer
import json
import os
import sys
import tempfile
import threading
import unittest
import zipfile
from pathlib import Path
from unittest.mock import Mock, patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import publish_cosmicvideos as publisher
import curseforge_release
import release_cosmicvideos as release


VERSION = "1.8.17-beta.1"
MP4 = "cosmicvideos/media/intro.mp4"
PROPERTIES = "cosmicvideos/media/intro.properties"


class PackageTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.jar = Path(self.temp.name) / f"CosmicVideos-{VERSION}.jar"
        self.original = b"small stand-in for the verified production movie"
        self.media_digest = hashlib.sha256(self.original).hexdigest()

    def package(self, *, movie=None, compression=zipfile.ZIP_STORED,
                mod_id="cosmicvideos", embedded_version=VERSION, property_changes=None):
        fields = {"size": str(len(self.original)), "sha256": self.media_digest,
                  "width": "3840", "height": "2160", "fps_num": "30", "fps_den": "1",
                  "duration_seconds": "1.0", "video_codec": "h264", "audio_codec": "aac"}
        fields.update(property_changes or {})
        with zipfile.ZipFile(self.jar, "w") as archive:
            archive.writestr(MP4, self.original if movie is None else movie, compress_type=compression)
            fields["data_offset"] = str(30 + len(MP4.encode("ascii")))
            archive.writestr(PROPERTIES, "".join(f"{key}={value}\n" for key, value in fields.items()))
            archive.writestr("META-INF/neoforge.mods.toml",
                             f'[[mods]]\nmodId="{mod_id}"\nversion="{embedded_version}"\n')
        with self.jar.open("rb") as stream:
            jar_digest = hashlib.file_digest(stream, "sha256").hexdigest()
        size = self.jar.stat().st_size
        receipt = {"filename": self.jar.name, "sha256": jar_digest, "bytes": size,
                   "mp4": {"bytes": len(self.original), "sha256": self.media_digest,
                           "width": 3840, "height": 2160, "audio_codec": "aac",
                           "source_matches_packaged": True}}
        asset = {"id": 100, "name": self.jar.name, "digest": f"sha256:{jar_digest}",
                 "size": size, "state": "uploaded"}
        return receipt, asset, fields

    def test_production_and_actions_receipts_identify_the_same_verified_media(self):
        receipt, asset, fields = self.package()
        self.assertEqual(publisher.verify_package(self.jar, receipt, asset, VERSION), self.media_digest)
        del receipt["mp4"]
        receipt["media"] = fields
        self.assertEqual(publisher.verify_package(self.jar, receipt, asset, VERSION), self.media_digest)

    def test_asset_and_receipt_must_independently_match_the_actual_jar(self):
        receipt, asset, _ = self.package()
        for field, value in (("name", "other.jar"), ("state", "open"), ("size", 1),
                             ("digest", "sha256:" + "0" * 64)):
            with self.subTest(asset=field), self.assertRaises(ValueError):
                publisher.verify_package(self.jar, receipt, dict(asset, **{field: value}), VERSION)
        for field, value in (("filename", "other.jar"), ("bytes", 1), ("sha256", "0" * 64)):
            with self.subTest(receipt=field), self.assertRaises(ValueError):
                publisher.verify_package(self.jar, dict(receipt, **{field: value}), asset, VERSION)

    def test_coherent_outer_hashes_cannot_mask_wrong_media_or_metadata(self):
        for options in ({"movie": b"x" * len(self.original)}, {"compression": zipfile.ZIP_DEFLATED},
                        {"mod_id": "cosmicdungeon"}, {"embedded_version": "1.8.16-beta.1"},
                        {"property_changes": {"sha256": "0" * 64}},
                        {"property_changes": {"size": "1"}},
                        {"property_changes": {"width": "1920", "height": "1080"}},
                        {"property_changes": {"audio_codec": ""}}):
            with self.subTest(options=options):
                receipt, asset, _ = self.package(**options)
                with self.assertRaises(ValueError):
                    publisher.verify_package(self.jar, receipt, asset, VERSION)
        receipt, asset, _ = self.package()
        for field, value in (("bytes", 1), ("sha256", "0" * 64)):
            with self.subTest(source=field), self.assertRaises(ValueError):
                evidence = dict(receipt, mp4=dict(receipt["mp4"], **{field: value}))
                publisher.verify_package(self.jar, evidence, asset, VERSION)

    def test_reduced_media_requires_verified_master_and_matching_decode_checks(self):
        receipt, asset, fields = self.package(property_changes={'width': '1280', 'height': '720'})
        del receipt['mp4']
        stream = dict(width=1280, height=720, frames=30, fps='30/1', duration=1.0, aspect='16:9',
                      channels=2, sample_rate=48000, audio_codec='aac', video_codec='h264', bytes=len(self.original))
        receipt.update(media=fields, master_sha256=publisher.MASTER_SHA,
                       checks=dict(original=dict(stream, width=3840, height=2160, bytes=1000),
                                   distribution=stream, audio='SHA256=' + 'a' * 64, full_decode=True))
        self.assertEqual(publisher.verify_package(self.jar, receipt, asset, VERSION, 720), self.media_digest)
        for broken in (dict(receipt, master_sha256='1' * 64),
                       dict(receipt, checks=dict(receipt['checks'], full_decode=False)),
                       dict(receipt, media=dict(fields, sha256='2' * 64))):
            with self.assertRaises(ValueError):
                publisher.verify_package(self.jar, broken, asset, VERSION, 720)
        with self.assertRaises(ValueError):
            publisher.verify_package(self.jar, receipt, asset, VERSION)


class DistributionTests(unittest.TestCase):
    def test_only_explicit_size_rejection_allows_a_retry(self):
        for reason in ('HTTP 413', 'HTTP 400 (API 42): File is too large', 'HTTP 422: Upload size exceeds the limit'):
            self.assertTrue(publisher.size_rejection('CurseForge returned ' + reason))
        for reason in ('HTTP 403', 'HTTP 400: Invalid upload', 'HTTP 503: file is too large',
                       'HTTP 400: manual review', 'HTTP 429: too many requests', 'connection failed'):
            self.assertFalse(publisher.size_rejection('CurseForge returned ' + reason))

    def test_approved_ladder_stops_after_one_acceptance_or_uncertain_outcome(self):
        for results in ([123], [False, 32], [False, False, False, 987],
                        [RuntimeError('ambiguous')], [None], [False, False, False, False]):
            with patch.object(release, 'publish', side_effect=results) as submit, patch('builtins.print'):
                if type(results[-1]) is int:
                    release.release('v1.9.4-beta.1', Path('test'))
                else:
                    with self.assertRaises(RuntimeError):
                        release.release('v1.9.4-beta.1', Path('test'))
                self.assertEqual([call.kwargs['height'] for call in submit.call_args_list],
                                 [720, 540, 480, 360][:len(results)])
        with patch.object(release, 'publish') as submit, self.assertRaises(ValueError):
            release.release('v1.8.17-beta.1', Path('test'))
        submit.assert_not_called()


    def test_live_journal_size_decision_is_idempotent(self):
        tag, sha = 'v1.9.4-beta.1', 'a' * 40
        assets = {'curseforge-receipt.json': {'commit': sha, 'version': tag[1:], 'status': 'submitted',
                                              'files': {'main': {'project_id': 1326805, 'file_id': 12}}}}
        stem = 'CosmicVideos-' + tag[1:]
        assets[stem + '.jar'] = dict(state='uploaded', digest='sha256:hash', id=1, name=stem + '.jar', size=10)
        assets[stem + '-receipt.json'] = dict(git_sha=sha, sha256='hash', id=2, digest='sha256:proof')

        def git(operation, *args):
            return {'cat-file': 'tag', 'rev-parse': sha, 'show': 'mod_version=1.9.4-beta.1\n'
                    'curseforgeProjectId=1326805\nminecraft_version=1.21.10'}.get(operation, '')

        def save(command, check):
            path = Path(command[4])
            self.assertNotIn(path.name, assets)
            assets[path.name] = json.loads(path.read_text())

        with tempfile.TemporaryDirectory() as directory, patch.dict(os.environ, CURSEFORGE_API_TOKEN='sample'), \
                patch.object(publisher, 'git', git), patch.object(publisher, 'load_json', lambda d, a: a), \
                patch.object(publisher, 'published_release', return_value=({'id': 5}, assets)), \
                patch.object(publisher, 'download_asset'), patch.object(publisher, 'verify_package'), \
                patch.object(publisher, 'game_version_names'), patch.object(publisher, 'MultipartFile'), \
                patch.object(publisher.subprocess, 'run', save), \
                patch.object(publisher, 'request', side_effect=[[], RuntimeError('CurseForge returned HTTP 413')]) as request:
            self.assertIs(publisher.publish(tag, Path(directory), height=720), False)
            self.assertIs(publisher.publish(tag, Path(directory), height=720), False)
            self.assertEqual(request.call_count, 2)
            assets.pop('cosmicvideos-curseforge-rejected.json')
            with self.assertRaisesRegex(ValueError, 'earlier upload'):
                publisher.publish(tag, Path(directory), height=720)
            self.assertEqual(request.call_count, 2)


class UploadTests(unittest.TestCase):
    def setUp(self):
        self.identity = {"project_id": 1838591, "asset_id": 100, "tag": "v" + VERSION}
        self.saved = {}

    def checkpoint(self, key, document):
        self.assertNotIn(key, self.saved)
        self.saved[key] = document

    def test_upload_intent_precedes_submission_and_completed_retry_is_read_only(self):
        def complete():
            self.assertEqual(self.saved["attempt"]["identity"], self.identity)
            self.assertNotIn("accepted", self.saved)
            return {"id": 12345}

        result = publisher.upload_once(self.identity, None, None, self.checkpoint, complete)
        self.assertEqual(result, 12345)
        self.assertEqual(self.saved["accepted"]["file_id"], 12345)
        never = Mock(side_effect=AssertionError("must not write or upload again"))
        self.assertEqual(publisher.upload_once(self.identity, self.saved["attempt"],
                                               self.saved["accepted"], never, never), result)
        with self.assertRaises((RuntimeError, ValueError)):
            publisher.upload_once(dict(self.identity, asset_id=999), self.saved["attempt"],
                                  self.saved["accepted"], never, never)

    def test_failure_to_store_intent_prevents_upload(self):
        upload = Mock()
        with self.assertRaises(OSError):
            publisher.upload_once(self.identity, None, None, Mock(side_effect=OSError), upload)
        upload.assert_not_called()

    def test_interrupted_upload_or_invalid_file_id_requires_reconciliation(self):
        for response in (ConnectionError("transport dropped"), {}, {"id": 0},
                         {"id": -1}, {"id": "123"}, {"id": True}):
            with self.subTest(response=response):
                self.saved.clear()
                upload = Mock(side_effect=response) if isinstance(response, Exception) else Mock(return_value=response)
                with self.assertRaises((ConnectionError, ValueError, RuntimeError)):
                    publisher.upload_once(self.identity, None, None, self.checkpoint, upload)
                self.assertEqual(set(self.saved), {"attempt"})
                never = Mock(side_effect=AssertionError("unknown upload outcome must block retries"))
                with self.assertRaises((RuntimeError, ValueError)):
                    publisher.upload_once(self.identity, self.saved["attempt"], None, never, never)

    def test_lost_success_checkpoint_cannot_repeat_an_accepted_upload(self):
        def interrupted(key, document):
            if key == "accepted":
                raise OSError("receipt service unavailable")
            self.checkpoint(key, document)

        upload = Mock(return_value={"id": 12345})
        with self.assertRaises(OSError):
            publisher.upload_once(self.identity, None, None, interrupted, upload)
        self.assertEqual(upload.call_count, 1)
        with self.assertRaises((ValueError, RuntimeError)):
            publisher.upload_once(self.identity, self.saved["attempt"], None, self.checkpoint, upload)
        self.assertEqual(upload.call_count, 1)


class MultipartTests(unittest.TestCase):
    def test_urllib_sends_length_delimited_multipart_with_bounded_file_chunks(self):
        received = {}

        class Receiver(BaseHTTPRequestHandler):
            def do_POST(self):
                received["length"] = int(self.headers.get("Content-Length", 0))
                received["transfer_encoding"] = self.headers.get("Transfer-Encoding")
                received["content_type"] = self.headers["Content-Type"]
                received["body"] = self.rfile.read(received["length"])
                self.send_response(200)
                self.end_headers()
                self.wfile.write(b'{"id": 12345}')

            def log_message(self, *args):
                pass

        metadata = {"releaseType": "beta", "displayName": "CosmicVideos"}
        original = bytes(range(64))
        with tempfile.TemporaryDirectory() as temp, HTTPServer(("127.0.0.1", 0), Receiver) as server:
            artifact = Path(temp) / "CosmicVideos.jar"
            artifact.write_bytes(original)
            body = publisher.MultipartFile(metadata, artifact)
            with patch.object(publisher, "BLOCK", 9):
                streamed_chunks = list(body)[1:-1]
                self.assertGreater(len(streamed_chunks), 1)
                self.assertTrue(all(len(part) <= 9 for part in streamed_chunks))
                self.assertEqual(b"".join(streamed_chunks), original)
                thread = threading.Thread(target=server.handle_request, daemon=True)
                server.timeout = 5
                thread.start()
                with patch.object(curseforge_release, "API", f"http://127.0.0.1:{server.server_port}"), \
                        patch.dict(os.environ, {"no_proxy": "127.0.0.1", "NO_PROXY": "127.0.0.1"}):
                    response = publisher.request("/test", "local-test", body, body.content_type,
                                                 content_length=body.content_length)
                thread.join(5)
                self.assertFalse(thread.is_alive())
        self.assertEqual(response, {"id": 12345})
        self.assertEqual(received["length"], len(received["body"]))
        self.assertEqual(received["length"], body.content_length)
        self.assertIsNone(received["transfer_encoding"])
        header = f"Content-Type: {received['content_type']}\r\n\r\n".encode("ascii")
        parts = BytesParser(policy=policy.default).parsebytes(header + received["body"]).get_payload()
        self.assertEqual([p.get_param("name", header="Content-Disposition") for p in parts], ["metadata", "file"])
        self.assertEqual(json.loads(parts[0].get_payload(decode=True)), metadata)
        self.assertEqual(parts[1].get_filename(), artifact.name)
        self.assertEqual(parts[1].get_payload(decode=True), original)


if __name__ == "__main__":
    unittest.main()
