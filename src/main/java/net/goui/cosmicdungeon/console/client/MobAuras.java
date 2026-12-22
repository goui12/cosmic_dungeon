package net.goui.cosmicdungeon.console.client;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLPaths;

/** Keep the existing particle preference usable even when the companion is removed. */
public final class MobAuras {
    private MobAuras() {}
    private static Boolean active;

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("cosmicdungeon/console")
                .resolve(Minecraft.getInstance().getUser().getProfileId() + ".properties");
    }

    private static Properties read(Path file) throws IOException {
        var props = new Properties();
        if (Files.isRegularFile(file)) try (var in = Files.newInputStream(file)) { props.load(in); }
        return props;
    }

    public static boolean enabled() {
        if (active == null) {
            try { active = Boolean.parseBoolean(read(file()).getProperty("particles","true")); }
            catch (IOException | IllegalArgumentException ignored) { active = true; }
        }
        return active;
    }

    static void set(boolean value) { active = value; }

    static void save(Path path, boolean value) throws IOException {
        var props = read(path);
        props.setProperty("particles", Boolean.toString(value));
        Files.createDirectories(path.getParent());
        var tmp = Files.createTempFile(path.getParent(),"auras",".tmp");
        try {
            try (var out = Files.newOutputStream(tmp)) { props.store(out,"Cosmic Dungeon performance"); }
            try { Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(tmp); }
    }

    public static boolean toggle() {
        active = !enabled();
        try { save(file(), active); return true; }
        catch (IOException | IllegalArgumentException failed) { return false; }
    }
}
