package net.goui.cosmicvideos.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Seekable FFmpeg input into a STORED entry. The packager verifies the actual byte range. */
final class PackedIntro {
    private PackedIntro() {}

    static String input(Path modJar) throws IOException {
        Path jar = modJar.toAbsolutePath();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var media = zip.getEntry("cosmicvideos/media/intro.mp4");
            var info = zip.getEntry("cosmicvideos/media/intro.properties");
            if (media == null || info == null || media.getMethod() != ZipEntry.STORED || info.getSize() > 8192) {
                throw new IOException("CosmicVideos does not contain a seekable introduction");
            }
            var properties = new Properties();
            try (var stream = zip.getInputStream(info)) {
                properties.load(stream);
            }
            long offset = Long.parseLong(properties.getProperty("data_offset"));
            long size = Long.parseLong(properties.getProperty("size"));
            if (size < 1 || size != media.getSize() || offset < 0 || offset > Files.size(jar) - size) {
                throw new IOException("Invalid CosmicVideos media range");
            }
            return "subfile,,start," + offset + ",end," + (offset + size) + ",,:file:" + jar;
        }
    }
}
