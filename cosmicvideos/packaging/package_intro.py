"""Assemble the distributable client mod. The selected distribution MP4 is stored byte-for-byte."""
import argparse
import hashlib
import json
import math
import os
import shutil
import struct
import subprocess
import tempfile
import zipfile
from fractions import Fraction
from pathlib import Path

from arm64_libraries import resources as arm64_resources
from distribution import PROFILES

LIMIT = 2_000_000_000  # Conservative decimal interpretation of CurseForge's limit.
MP4 = "cosmicvideos/media/intro.mp4"
META = "cosmicvideos/media/intro.properties"
PLATFORMS = ("windows-x86_64", "linux-x86_64", "linux-arm64", "macosx-x86_64", "macosx-arm64")
BUFFER = 1024 * 1024
FACADE = "net/goui/cosmicvideos/client/CosmicIntroPlayer.class"


def probe_media(path, ffprobe, fixture=False, distribution_height=0):
    args = [ffprobe, "-v", "error", "-print_format", "json", "-show_streams", "-show_format", str(path)]
    info = json.loads(subprocess.run(args, check=True, capture_output=True).stdout)
    container = info["format"]
    if "mp4" not in container["format_name"].split(","):
        raise ValueError("Expected an MP4 container")
    streams = info["streams"]
    video = next((s for s in streams if s["codec_type"] == "video" and
                  not s.get("disposition", {}).get("attached_pic")), None)
    audio = next((s for s in streams if s["codec_type"] == "audio"), None)
    if not (video and audio):
        raise ValueError("The release export must have both a video stream and an audio stream")
    width, height = video["width"], video["height"]
    if distribution_height:
        if (fixture or distribution_height not in PROFILES or height != distribution_height
                or width != 2 * round(height * 8 / 9) or video["codec_name"] != "h264" or audio["codec_name"] != "aac"):
            raise ValueError("Expected a matching 16:9 distribution copy with H.264 and AAC")
    elif not fixture and (max(width, height) < 3840 or min(width, height) < 2160):
        raise ValueError(f"Expected the 4K export; got {width}x{height}")
    fps = video.get("avg_frame_rate")
    if fps in ("0/0", "0", None):
        fps = video["r_frame_rate"]
    rate = Fraction(fps)
    duration = float(container["duration"])
    if rate <= 0 or not math.isfinite(duration) or duration <= 0:
        raise ValueError("Expected a positive duration and frame rate")
    return dict(width=width, height=height, fps_num=rate.numerator, fps_den=rate.denominator,
                duration_seconds=container["duration"], video_codec=video["codec_name"],
                audio_codec=audio["codec_name"])


def local_data_offset(path, entry):
    with path.open("rb") as src:
        src.seek(entry.header_offset)
        header = src.read(30)
    if len(header) != 30 or header[:4] != b"PK\x03\x04":
        raise ValueError("Cannot locate MP4 local ZIP header")
    name_length, extra_length = struct.unpack_from("<HH", header, 26)
    return entry.header_offset + 30 + name_length + extra_length


def zip_info(name, method):
    info = zipfile.ZipInfo(name)
    info.compress_type = method
    info.external_attr = 0o100644 << 16
    return info


def include_decoder(name):
    if not name.startswith("org/bytedeco/") or name.endswith("/"):
        return False
    # Only the FFmpeg grabber, frame containers, and JavaCPP bindings are used.
    if name.startswith("org/bytedeco/javacv/"):
        family = name.rsplit("/", 1)[-1].split("$", 1)[0].split(".", 1)[0]
        return family in {"Frame", "FrameGrabber", "FFmpegFrameGrabber", "FFmpegLogCallback"}
    if not name.startswith(("org/bytedeco/ffmpeg/", "org/bytedeco/javacpp/")):
        return False
    return name.rsplit("/", 1)[-1] not in {"ffmpeg", "ffprobe", "ffmpeg.exe", "ffprobe.exe"}


def write_decoder(dest, dependencies):
    names = set(dest.namelist())
    for name, data in arm64_resources(p for p in dependencies if p.suffix == ".deb"):
        dest.writestr(zip_info(name, zipfile.ZIP_DEFLATED), data)
        names.add(name)
    for path in sorted((p for p in dependencies if p.suffix != ".deb"), key=lambda p: p.name):
        with zipfile.ZipFile(path) as dep:
            for entry in sorted(dep.infolist(), key=lambda z: z.filename):
                name = entry.filename
                if not include_decoder(name):
                    continue
                if name in names:
                    raise ValueError(f"Unexpected duplicate decoder resource {name}")
                with dep.open(entry) as src, dest.open(zip_info(name, zipfile.ZIP_DEFLATED), "w") as out:
                    shutil.copyfileobj(src, out, BUFFER)
                names.add(name)
    for name in ("javacv/FFmpegFrameGrabber.class", "javacpp/Loader.class", "ffmpeg/global/avcodec.class"):
        if f"org/bytedeco/{name}" not in names:
            raise ValueError(f"Missing decoder class {name}")
    for platform in PLATFORMS:
        for group, library in (("ffmpeg", "jniavcodec"), ("javacpp", "jnijavacpp")):
            prefix = f"org/bytedeco/{group}/{platform}/"
            if not any(n.startswith(prefix) and library in n[len(prefix):] for n in names):
                raise ValueError(f"Missing {library} for {platform}")


def check_runtime(runtime):
    with zipfile.ZipFile(runtime) as jar:
        for name in jar.namelist():
            if name.lower().endswith(".mp4") or name.startswith(("org/bytedeco/", "cosmicvideos/", "net/goui/cosmicvideos/")):
                raise ValueError(f"Video add-on content in main runtime {runtime.name}: {name}")


def write_media(dest, path, source, metadata):
    size = source.stat().st_size
    if dest.fp.tell() + size >= LIMIT:
        raise ValueError("Decoder and unchanged MP4 exceed the 2 GB limit before the ZIP directory")
    digest = hashlib.sha256()
    info = zip_info(MP4, zipfile.ZIP_STORED)
    info.file_size = size
    with dest.open(info, "w") as out, source.open("rb") as src:
        for chunk in iter(lambda: src.read(BUFFER), b""):
            digest.update(chunk)
            out.write(chunk)
    if info.file_size != size:
        raise ValueError("MP4 changed size during packaging")
    dest.fp.flush()
    offset = local_data_offset(path, info)
    fields = dict(metadata, data_offset=offset, size=size, sha256=digest.hexdigest())
    properties = "".join(f"{key}={value}\n" for key, value in fields.items()).encode("ascii")
    dest.writestr(zip_info(META, zipfile.ZIP_STORED), properties)
    return fields


def verify_media(jar_path, source, fields):
    if jar_path.stat().st_size >= LIMIT:
        raise ValueError(f"Finished JAR must be below 2 GB; got {jar_path.stat().st_size:,} bytes")
    with zipfile.ZipFile(jar_path) as jar:
        mp4 = jar.getinfo(MP4)
        if mp4.compress_type != zipfile.ZIP_STORED or mp4.file_size != fields["size"]:
            raise ValueError("Packaged MP4 has unexpected storage method or byte length")
        if local_data_offset(jar_path, mp4) != fields["data_offset"]:
            raise ValueError("Packaged MP4 byte offset changed")
        packaged_fields = dict(line.split("=", 1) for line in jar.read(META).decode("ascii").splitlines())
        if packaged_fields != {key: str(value) for key, value in fields.items()}:
            raise ValueError("Playback metadata does not match release source")
        with jar.open(mp4) as stream:
            packaged_hash = hashlib.file_digest(stream, "sha256").hexdigest()
    with source.open("rb") as stream:
        if packaged_hash != fields["sha256"] or packaged_hash != hashlib.file_digest(stream, "sha256").hexdigest():
            raise ValueError("Packaged MP4 and source SHA-256 do not match")


def package(code, runtime, media, ffprobe, output, dependencies, fixture=False, distribution_height=0):
    if fixture and output.name != "CosmicVideos-fixture.jar":
        raise ValueError("Fixture output must be named CosmicVideos-fixture.jar")
    source = Path(media).resolve()
    if not source.is_file() or source.suffix.lower() != ".mp4":
        raise ValueError("Supply the external intro export using -PcosmicVideo=/absolute/path/to/intro.mp4")
    if source.is_relative_to(Path(__file__).resolve().parents[2]):
        raise ValueError("Keep the MP4 outside the source checkout")
    if source.stat().st_size >= LIMIT:
        raise ValueError(f"Source is {source.stat().st_size:,} bytes; the unchanged MP4 cannot fit below 2 GB")
    metadata = probe_media(source, ffprobe, fixture, distribution_height)
    check_runtime(runtime)
    output.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(code) as template:
        names = template.namelist()
        if FACADE not in names or "META-INF/neoforge.mods.toml" not in names:
            raise ValueError("Expected the compiled CosmicVideos player and NeoForge metadata")
        if MP4 in names or META in names or any(name.startswith("org/bytedeco/") for name in names):
            raise ValueError("Unexpected bundled media or decoder in player-only input")
    with tempfile.NamedTemporaryFile(dir=output.parent, prefix=".cosmicvideos-", suffix=".tmp", delete=False) as tmp:
        path = Path(tmp.name)
    try:
        shutil.copyfile(code, path)
        with zipfile.ZipFile(path, "a") as dest:
            write_decoder(dest, dependencies)
            fields = write_media(dest, path, source, metadata)
        verify_media(path, source, fields)
        os.replace(path, output)
        print(json.dumps(dict(fields, jar=str(output), jar_bytes=output.stat().st_size), indent=2))
    finally:
        path.unlink(missing_ok=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for arg in ("code", "runtime", "output"):
        parser.add_argument("--" + arg, type=Path, required=True)
    parser.add_argument("--ffprobe", default="ffprobe")
    parser.add_argument("--fixture", action="store_true")
    parser.add_argument("--distribution-height", type=int, default=0)
    parser.add_argument("--media", required=True)
    parser.add_argument("--dependencies", type=Path, nargs="+", required=True)
    try:
        package(**vars(parser.parse_args()))
    except (OSError, ValueError, KeyError, zipfile.BadZipFile, subprocess.SubprocessError) as err:
        parser.exit(1, f"CosmicVideos packaging failed: {err}\n")
