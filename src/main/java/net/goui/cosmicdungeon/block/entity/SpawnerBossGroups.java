package net.goui.cosmicdungeon.block.entity;

import com.mojang.serialization.Codec;
import java.util.*;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.dungeon.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** A developer encounter stays occupied even when the last visible member leaves the ticking area. */
@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class SpawnerBossGroups extends SavedData {
    static final String TEST_SOURCE = "cosmicdungeon:developer_boss_source";
    static final Codec<SpawnerBossGroups> CODEC = Codec.unboundedMap(Codec.STRING,
            Codec.STRING.xmap(UUID::fromString, UUID::toString).listOf()).xmap(SpawnerBossGroups::new, SpawnerBossGroups::snapshot);
    private static final SavedDataType<SpawnerBossGroups> TYPE = new SavedDataType<>(
            "cosmicdungeon_dev_boss_groups_v1", SpawnerBossGroups::new, CODEC);
    private final Map<String, Set<UUID>> groups = new HashMap<>();

    SpawnerBossGroups() {}
    private SpawnerBossGroups(Map<String, List<UUID>> data) {
        data.forEach((source, members) -> { if (!members.isEmpty()) groups.put(source, new HashSet<>(members)); });
    }
    private Map<String, List<UUID>> snapshot() {
        Map<String, List<UUID>> result = new HashMap<>();
        groups.forEach((source, members) -> result.put(source, List.copyOf(members)));
        return result;
    }
    private static SpawnerBossGroups get(ServerLevel level) {
        // A development restore replaces this dimension's files and clears its data cache.
        // Occupancy must rewind with its entities. Physical runs bypass the copied ledger.
        return level.getDataStorage().computeIfAbsent(TYPE);
    }
    private static String key(ServerLevel level, CosmicSpawnerBlockEntity owner) {
        return level.dimension().location() + "/" + owner.oneShotSpawnTag();
    }
    static boolean occupied(ServerLevel level, String tag) {
        return get(level).occupied(level.dimension().location() + "/" + tag);
    }
    boolean occupied(String source) { return groups.containsKey(source); }
    void add(String source, UUID member) {
        if (groups.computeIfAbsent(source, ignored -> new HashSet<>()).add(member)) setDirty();
    }
    void release(String source, UUID member) {
        var members = groups.get(source);
        if (members != null && members.remove(member)) {
            if (members.isEmpty()) groups.remove(source);
            setDirty();
        }
    }

    static boolean active(ResourceKey<Level> dimension, int slot, DungeonRunState state) {
        return state == DungeonRunState.ACTIVE && DungeonInstanceSlots.slotOf(dimension).filter(id -> id == slot).isPresent();
    }
    public static boolean activeRun(ServerLevel level) {
        return DungeonRunRegistryData.get(level.getServer()).findRunForInstanceDimension(level.dimension())
                .filter(run -> active(level.dimension(), run.instanceSlot(), run.stateEnum())).isPresent();
    }
    static boolean maySpawn(ServerLevel level, CosmicSpawnerBlockEntity owner) {
        if (DungeonInstanceSlots.slotOf(level.dimension()).isPresent()) return activeRun(level);
        return SpawnerDevelopmentMigration.developmentWorld(level) && !get(level).occupied(key(level, owner));
    }
    static void remember(ServerLevel level, CosmicSpawnerBlockEntity owner, List<Entity> members) {
        var groups = get(level);
        String source = key(level, owner);
        for (var member : members) {
            member.getPersistentData().putString(TEST_SOURCE, source);
            groups.add(source, member.getUUID());
            SpawnerOccupants.get(level).release(member.getUUID());
        }
    }
    public static void removed(Entity member, Entity.RemovalReason reason) {
        if (!reason.shouldDestroy() || !(member.level() instanceof ServerLevel level)
                || !CosmicSpawnerAwareness.managed(member)) return;
        member.getPersistentData().getString(TEST_SOURCE).ifPresent(source -> {
            // A test member may have crossed a portal after admission. Release the original world only.
            int separator = source.lastIndexOf('/');
            if (separator < 1) return;
            var dimension = net.minecraft.resources.ResourceLocation.tryParse(source.substring(0, separator));
            if (dimension == null) return;
            var origin = level.getServer().getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimension));
            if (origin != null) get(origin).release(source, member.getUUID());
        });
    }

    static boolean excludeFromRun(ResourceKey<Level> dimension, net.minecraft.nbt.CompoundTag data) {
        return data.getString(TEST_SOURCE).filter(source -> !source.isBlank()).isPresent()
                && DungeonInstanceSlots.slotOf(dimension).isPresent();
    }

    // Snapshot copies can contain unloaded chunks. Reject only developer test members at physical-world admission.
    // This leaves the source world, the archived files and unrelated hand-placed encounters unchanged.
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onLoad(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)) return;
        var entity = event.getEntity();
        if (!CosmicSpawnerAwareness.managed(entity) || DungeonInstanceSlots.slotOf(level.dimension()).isEmpty()) return;
        if (excludeFromRun(level.dimension(), entity.getPersistentData())) event.setCanceled(true);
        else SpawnerOccupants.get(level).copiedEntity(entity.getPersistentData());
    }
}
