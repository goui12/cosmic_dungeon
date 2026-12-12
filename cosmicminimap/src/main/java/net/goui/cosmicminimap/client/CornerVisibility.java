package net.goui.cosmicminimap.client;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** One preference per Minecraft account. Files are read once and written only on user changes. */
final class CornerVisibility {
    private final Path file;
    private boolean visible;
    private boolean writable = true;

    CornerVisibility(Path file) {
        this.file = file;
        // Only a newly created profile starts visible. An explicit legacy opt-out stays off.
        if (Files.notExists(file)) { visible = true; return; }
        try {
            if (Files.size(file) > 16) throw new IOException("Unexpected preference length");
            visible = switch (Files.readString(file).trim()) {
                case "true" -> true;
                case "false" -> false;
                default -> throw new IOException("Unrecognized map visibility preference");
            };
        } catch (IOException e) {
            writable = false;
            com.mojang.logging.LogUtils.getLogger().warn("Could not read the corner-map preference", e);
        }
    }
    boolean visible() { return visible; }

    void set(boolean enabled) {
        if (visible == enabled) return;
        visible = enabled;
        if (!writable) return;
        try {
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(), "visibility-", ".tmp");
            try {
                Files.writeString(temp, Boolean.toString(enabled));
                try {
                    Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not save the corner-map preference", e);
        }
    }
}
