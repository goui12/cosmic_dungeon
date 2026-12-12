package net.goui.cosmicdungeon.block.entity;

import com.mojang.logging.LogUtils;
import java.util.Map;
import java.util.WeakHashMap;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.dungeon.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Context is established after chunk admission. Never upgrades instance/snapshot files or forces chunks. */
@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class SpawnerDevelopmentMigration {
    private static final Map<MinecraftServer, Totals> TOTALS = new WeakHashMap<>();
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();

    private static final class Totals {
        long upgraded, compatible, skipped;
        void report() {
            LOGGER.info("[SpawnerMigration] Session totals across chunk loads: upgraded={}, compatible loads={}, read-only loads={}",
                    upgraded, compatible, skipped);
        }
    }

    private SpawnerDevelopmentMigration() {}

    public static boolean developmentWorld(ServerLevel level) {
        if (!level.dimension().equals(Level.OVERWORLD) && DungeonDefinitions.byDimension(level.dimension()).isEmpty()) return false;
        // PREPARING and PAUSED are instance ownership too. The gameplay active-run query omits them.
        return DungeonRunRegistryData.get(level.getServer()).listAllRuns().stream()
                .noneMatch(run -> run.containsDimension(level.dimension()));
    }

    public static void loaded(CosmicSpawnerBlockEntity spawner) {
        if (!(spawner.getLevel() instanceof ServerLevel level)
                || (!spawner.isReadOnly() && !spawner.needsDevelopmentUpgrade())) return;
        var totals = TOTALS.computeIfAbsent(level.getServer(), ignored -> new Totals());
        if (spawner.isReadOnly()) {
            if (++totals.skipped <= 8)
                LOGGER.warn("[SpawnerMigration] Unsupported or malformed {} at {} in {}. Original data retained. "
                        + "Check the source version and repair the affected field before editing this spawner.",
                        spawner.readOnlyField(), spawner.getBlockPos(), level.dimension().location());
        } else if (developmentWorld(level)) {
            long start = System.nanoTime();
            spawner.upgradeDevelopmentData();
            totals.upgraded++;
            DungeonStartupTiming.record(DungeonStartupTiming.Phase.MIGRATION, start, 1);
        } else if (++totals.compatible == 1) {
            LOGGER.warn("[SpawnerMigration] Legacy spawner at {} in {} is read compatibly, without instance migration. "
                    + "Visit corresponding development chunks, allow upgrades to finish, then explicitly /world save "
                    + "the matching dungeon. Existing snapshots are never saved automatically.",
                    spawner.getBlockPos(), level.dimension().location());
        }
        long loads = totals.upgraded + totals.compatible + totals.skipped;
        if (loads == 1 || loads % 100 == 0) totals.report();
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        var totals = TOTALS.remove(event.getServer());
        if (totals != null) totals.report();
    }
}
