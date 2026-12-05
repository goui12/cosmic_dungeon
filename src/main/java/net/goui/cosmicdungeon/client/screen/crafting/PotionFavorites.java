package net.goui.cosmicdungeon.client.screen.crafting;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.goui.cosmicdungeon.playerclass.theurgist.VitalityPotions;

/** One local preference file per player and brewing class. No preference is sent with a craft request. */
final class PotionFavorites {
    private static final Gson JSON = new Gson();
    private final Path path;
    private final Set<String> keys = new TreeSet<>();
    private boolean writable = true;

    PotionFavorites(Path directory, UUID player, String role) {
        if (!Set.of("theurgist", "venefex").contains(role)) throw new IllegalArgumentException("Unknown brewing class");
        path = directory.resolve(player.toString()).resolve(role + ".json");
        if (!Files.exists(path)) return;
        try {
            if (Files.size(path) > 65536) throw new IOException("Oversized favorites file");
            var array = JsonParser.parseString(Files.readString(path)).getAsJsonArray();
            var loaded = new TreeSet<String>();
            for (var value : array) {
                if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
                    throw new IOException("Invalid favorite");
                loaded.add(key(value.getAsString()));
            }
            keys.addAll(loaded);
        } catch (IOException | RuntimeException ex) {
            writable = false;
            LogUtils.getLogger().warn("Could not read potion favorites {}", path, ex);
        }
    }

    static String key(String target) {
        return VitalityPotions.target(target).isPresent() ? VitalityPotions.RANKS.getFirst().targetId() : target;
    }

    Set<String> keys() { return Set.copyOf(keys); }

    void toggle(String target) {
        String key = key(target);
        if (!keys.remove(key)) keys.add(key);
        if (!writable) return;
        try {
            Files.createDirectories(path.getParent());
            Path temporary = Files.createTempFile(path.getParent(), "favorites-", ".tmp");
            try {
                Files.writeString(temporary, JSON.toJson(keys) + "\n");
                try {
                    Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException ex) {
            LogUtils.getLogger().warn("Could not save potion favorites {}", path, ex);
        }
    }
}
