"""Pin the small Debian ARM libraries omitted from the JavaCPP ARM64 FFmpeg preset."""
import hashlib
import io
import tarfile

# Hashes of the complete, unmodified Debian Bookworm packages. The ELF paths below
# are regular files, not the SONAME symlinks also present in the package.
PACKAGES = {
    "b737136a783067f8f202115ed820d955aea16b95a6f06c406cc4305f99d20d3e":
        ("libva2", "libva.so.2.1700.0", "libva.so.2"),
    "dd1c3981a81171f3886f14b56e2c13cb879111109e5b1e3e786c26641ab2cc2f":
        ("libva-drm2", "libva-drm.so.2.1700.0", "libva-drm.so.2"),
    "f5f15a46d02cf5d9fa52d4f1c54b8cf80c398711ad771a9938b12399b8d8090c":
        ("libdrm2", "libdrm.so.2.4.0", "libdrm.so.2"),
    "b76444b0259abfa416f8c1d9a652d208a24770667a1181aa52317b74d12a7a72":
        ("libudev1", "libudev.so.1.7.5", "libudev.so.1"),
}


def data_archive(deb):
    """Read the named data member from a verified version-2 Debian ar archive."""
    stream = io.BytesIO(deb)
    if stream.read(8) != b"!<arch>\n":
        raise ValueError("Invalid Debian archive")
    while header := stream.read(60):
        if len(header) != 60 or header[58:] != b"`\n":
            raise ValueError("Invalid Debian ar header")
        size = int(header[48:58])
        if header[:16].strip().rstrip(b"/") == b"data.tar.xz":
            return io.BytesIO(stream.read(size))
        stream.seek(size + size % 2, 1)
    raise ValueError("Missing Debian data.tar.xz")


def resources(paths):
    found = set()
    for path in sorted(paths):
        data = path.read_bytes()
        digest = hashlib.sha256(data).hexdigest()
        if digest not in PACKAGES or digest in found:
            raise ValueError(f"Unpinned or duplicate ARM64 Debian library package: {path.name}")
        found.add(digest)
        package, filename, soname = PACKAGES[digest]
        expected = {
            f"./usr/lib/aarch64-linux-gnu/{filename}": f"org/bytedeco/ffmpeg/linux-arm64/{soname}",
            f"./usr/share/doc/{package}/copyright": f"META-INF/licenses/cosmicvideos/debian-{package}.txt",
        }
        with tarfile.open(fileobj=data_archive(data), mode="r:xz") as tar:
            for original, target in expected.items():
                member = tar.getmember(original)
                if not member.isfile():
                    raise ValueError(f"Expected a regular file for {original}")
                with tar.extractfile(member) as stream:
                    yield target, stream.read()
    if found != PACKAGES.keys():
        missing = [PACKAGES[d][0] for d in PACKAGES.keys() - found]
        raise ValueError("Missing pinned ARM64 dependencies: " + ", ".join(sorted(missing)))
