package net.goui.cosmicdungeon.block.entity;

import java.util.*;
import net.goui.cosmicdungeon.Config;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Server-only derived index. Native Tags remain authoritative, including legacy placed spawners.
 * Visibility controls live edits. Separate saved UUIDs keep slots reserved when chunks unload.
 * Presets apply immediately on admission; later repair of authored equipment is fairly budgeted.
 */
@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class CosmicSpawnerEntities {
    private CosmicSpawnerEntities() {}
    private static final String PREFIX = "cosmic_spawner_";
    private static final Map<ServerLevel, SpawnerMembership<Entity>> LEVELS = new IdentityHashMap<>();
    private static final SpawnerMaintenanceQueue<CosmicSpawnerBlockEntity> MAINTENANCE = new SpawnerMaintenanceQueue<>();

    static final String DIMENSION = "cosmicdungeon:spawner_dimension";
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final Map<ServerLevel, Audit> AUDITS = new IdentityHashMap<>();

    private static final class Audit {
        final Set<UUID> examples = new HashSet<>();
        long conflicts;

        void record(ServerLevel level, Entity entity, Set<String> owners) {
            if (examples.contains(entity.getUUID())) return;
            conflicts++;
            if (examples.size() >= 8) return;
            examples.add(entity.getUUID());
            LOGGER.warn("[CosmicSpawner][AMBIGUOUS_OWNER] dimension={} entity={} candidates={} totalCandidates={}. "
                    + "Live edits skipped. Check copied SpawnData and the source preset, then resolve ownership.",
                    level.dimension().location(), entity.getUUID(), owners.stream().limit(8).map(CosmicSpawnerEntities::position).toList(),
                    owners.size());
        }
    }

    /** Call only on fresh, unadmitted entities, including passengers created during finalization. */
    static boolean assignFresh(Entity entity, String marker, ServerLevel source) {
        for (String tag : List.copyOf(entity.getTags()))
            if (!tag.equals(marker) && position(tag) != null) entity.removeTag(tag);
        if (!entity.getTags().contains(marker) && !entity.addTag(marker)) return false;
        entity.getPersistentData().putString(DIMENSION, source.dimension().location().toString());
        return true;
    }

    public static void openedInstance(ServerLevel level, Map<ResourceKey<Level>, ResourceKey<Level>> mapping) {
        var dimensions = new HashMap<String,String>();
        mapping.forEach((source, physical) -> dimensions.put(source.location().toString(), physical.location().toString()));
        SpawnerOccupants.opened(level, dimensions);
    }

    private static boolean sameDimension(Entity entity) {
        var data = entity.getPersistentData();
        return !data.contains(DIMENSION) || entity.level().dimension().location().toString().equals(data.getStringOr(DIMENSION, ""));
    }

    static String soleOwner(Entity entity) {
        String owner = null;
        for (String tag : entity.getTags()) {
            if (position(tag) == null) continue;
            if (owner != null) return null;
            owner = tag;
        }
        return owner != null && sameDimension(entity) ? owner : null;
    }

    public static void addedOrRetagged(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level) || entity.isRemoved()
                || level.getEntity(entity.getUUID()) != entity) return;
        Set<String> tags = new LinkedHashSet<>();
        for (String tag : entity.getTags()) if (position(tag) != null) tags.add(tag);
        var index = LEVELS.get(level);
        if (tags.size() > 1) AUDITS.computeIfAbsent(level, ignored -> new Audit()).record(level, entity, tags);
        if (tags.size() != 1 || !sameDimension(entity)) {
            if ((index != null && index.contains(entity.getUUID(), entity)) || tags.size() > 1)
                SpawnerOccupants.get(level).release(entity.getUUID());
            if (index != null) {
                index.remove(entity.getUUID(), entity);
                if (index.size() == 0) LEVELS.remove(level);
            }
            return;
        }
        if (index == null) { index = new SpawnerMembership<>(); LEVELS.put(level, index); }
        index.put(entity.getUUID(), entity, tags, entity.isAlive());
        var data = entity.getPersistentData();
        if (!data.contains(DIMENSION)) data.putString(DIMENSION, level.dimension().location().toString());
        updateSlot(level, entity, tags.iterator().next());
        // Admission is already bounded by native spawning/loading; never load the owning chunk.
        for (String tag : tags) {
            BlockPos pos = position(tag);
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof CosmicSpawnerBlockEntity spawner)
                spawner.maintainTaggedEntity(entity);
        }
    }
    public static void tagChanged(Entity entity, String tag) {
        if (tag.startsWith(PREFIX)) addedOrRetagged(entity);
    }
    public static void healthChanged(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        var index = LEVELS.get(level);
        if (index != null && index.contains(entity.getUUID(), entity)) {
            index.alive(entity.getUUID(), entity, entity.isAlive());
            updateSlot(level, entity, soleOwner(entity));
        }
    }
    private static void updateSlot(ServerLevel level, Entity entity, String source) {
        var slots = SpawnerOccupants.get(level);
        if (source != null && entity.isAlive() && !entity.getPersistentData().contains(SpawnerBossGroups.TEST_SOURCE))
            slots.claim(source, entity.getUUID());
        else slots.release(entity.getUUID());
    }

    /** Removal due to unloading, dimension transfer or server shutdown keeps the original slot. */
    public static void destroyed(Entity entity, Entity.RemovalReason reason) {
        if (!reason.shouldDestroy() || entity.isRemoved() || !(entity.level() instanceof ServerLevel level)
                || !CosmicSpawnerAwareness.managed(entity)) return;
        var key = entity.getPersistentData().getStringOr(DIMENSION, "");
        if (!key.isEmpty() && !key.equals(level.dimension().location().toString())) {
            var id = net.minecraft.resources.ResourceLocation.tryParse(key);
            if (id == null) return;
            var origin = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id);
            // A copied template entity must never free the original mob's development slot.
            var slots = net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots.slotOf(level.dimension());
            if (slots.isPresent() && !slots.equals(net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots.slotOf(origin))) return;
            level = level.getServer().getLevel(origin);
            if (level == null) return;
        }
        SpawnerOccupants.get(level).release(entity.getUUID());
    }
    public static void removed(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        var index = LEVELS.get(level);
        if (index != null) {
            index.remove(entity.getUUID(), entity);
            if (index.size() == 0) LEVELS.remove(level);
        }
    }
    public static boolean tracked(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        var index = LEVELS.get(level);
        return index != null && index.contains(entity.getUUID(), entity);
    }
    public static int count(ServerLevel level, String tag) {
        return SpawnerOccupants.get(level).count(tag) + (SpawnerBossGroups.occupied(level, tag) ? 1 : 0);
    }
    public static void request(CosmicSpawnerBlockEntity spawner, ServerLevel level, String tag) {
        var index = LEVELS.get(level);
        MAINTENANCE.request(spawner, level.getServer().getTickCount(), index == null ? 0 : index.size(tag));
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        MAINTENANCE.run(event.getServer().getTickCount(), Config.SPAWNER_MAINTENANCE_BUDGET.get(), spawner -> {
            if (spawner.isRemoved() || !(spawner.getLevel() instanceof ServerLevel level)) return;
            var index = LEVELS.get(level);
            if (index == null) return;
            Entity entity = index.next(spawner.oneShotSpawnTag());
            if (entity != null && !entity.isRemoved()) spawner.maintainTaggedEntity(entity);
        });
    }
    private static void report(ServerLevel level) {
        var audit = AUDITS.remove(level);
        if (audit != null) LOGGER.warn("[CosmicSpawner][AMBIGUOUS_OWNER] dimension={} conflicting admissions={} logged examples={}",
                level.dimension().location(), audit.conflicts, audit.examples.size());
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            report(level);
            LEVELS.remove(level);
            MAINTENANCE.removeIf(spawner -> spawner.getLevel() == level);
        }
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {
        List.copyOf(AUDITS.keySet()).forEach(CosmicSpawnerEntities::report);
        LEVELS.clear();
        MAINTENANCE.clear();
    }

    public static BlockPos position(String tag) {
        if (!tag.startsWith(PREFIX)) return null;
        String[] parts = tag.substring(PREFIX.length()).split("_", -1);
        if (parts.length != 3) return null;
        try {
            int x = Integer.parseInt(parts[0]), y = Integer.parseInt(parts[1]), z = Integer.parseInt(parts[2]);
            if (!tag.equals(PREFIX + x + "_" + y + "_" + z)) return null;
            return new BlockPos(x, y, z);
        } catch (NumberFormatException ignored) { return null; }
    }
}
