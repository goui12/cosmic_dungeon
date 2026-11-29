package net.goui.cosmicdungeon.dungeon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** A GameTest-owned empty physical instance, opened/closed by the native dungeon world manager. */
public final class DungeonInstanceTestLevel implements AutoCloseable {
    private final MinecraftServer server;
    private final ResourceKey<Level> key;
    private final Path directory;

    public DungeonInstanceTestLevel(ServerLevel template, int slot) throws IOException {
        this(template, freshRunKey(template, slot));
    }

    private static ResourceKey<Level> freshRunKey(ServerLevel template, int slot) {
        var generator = template.dimension();
        var fixture = new DungeonDefinition("rf_gametest", generator, List.of(generator));
        long generation = Math.max(1L, UUID.randomUUID().getLeastSignificantBits() & Long.MAX_VALUE);
        return DungeonInstanceSlots.mapping(fixture, slot, generation).get(generator);
    }

    /** Make a temporary real level with the exact template key used by the production authoring checks. */
    public DungeonInstanceTestLevel(ServerLevel template, ResourceKey<Level> physical) throws IOException {
        server = template.getServer();
        // CI does not install the authored D1 snapshot. Its flat GameTest level is a real loaded
        // template with a registered LevelStem, cloned by the same open() path as a saved run.
        var generator = template.dimension();
        if (server.getLevel(generator) != template) throw new IOException("GameTest template is not live");
        server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM)
                .getOrThrow(ResourceKey.create(Registries.LEVEL_STEM, generator.location()));
        key = physical;
        if (server.getLevel(key) != null) throw new IOException("GameTest instance key already exists");
        directory = DungeonWorldSnapshotService.getDimensionFolder(server,key);
        Files.createDirectories(directory.getParent());
        Files.createDirectory(directory); // Atomically claim a fresh directory. Never adopt an existing one.
        try {
            DungeonInstanceWorlds.get(server).open(generator,key);
        } catch (IOException | RuntimeException failure) {
            try { close(); } catch (IOException cleanup) { failure.addSuppressed(cleanup); }
            throw failure;
        }
    }

    public ServerLevel level() {return server.getLevel(key);}

    @Override public void close() throws IOException {
        DungeonInstanceWorlds.get(server).close(key);
        new DungeonSnapshotFiles().remove(directory);
    }
}
