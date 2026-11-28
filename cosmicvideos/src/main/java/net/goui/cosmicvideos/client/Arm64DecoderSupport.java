package net.goui.cosmicvideos.client;

import java.io.IOException;
import org.bytedeco.javacpp.Loader;

/** The upstream Linux/AArch64 FFmpeg classifier links VA-API, DRM and udev but doesn't preload them. */
final class Arm64DecoderSupport {
    private static boolean ready;

    private Arm64DecoderSupport() {}

    static synchronized void prepare() throws IOException {
        if (ready || !"linux-arm64".equals(Loader.getPlatform())) return;
        // Loading the SONAMEs first allows the dynamic linker to resolve libavutil's dependencies
        // without adding paths to the player's environment or affecting other platforms.
        for (String name : new String[] { "libudev.so.1", "libva.so.2", "libdrm.so.2", "libva-drm.so.2" }) {
            var library = Arm64DecoderSupport.class.getResource("/org/bytedeco/ffmpeg/linux-arm64/" + name);
            if (library == null) throw new IOException("Missing bundled ARM64 decoder library " + name);
            System.load(Loader.cacheResource(library).getAbsolutePath());
        }
        ready = true;
    }
}
