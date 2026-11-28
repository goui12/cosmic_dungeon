package net.goui.cosmicdungeon.dungeon.d1;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.goui.cosmicdungeon.dungeon.DungeonDefinitions;
import net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Optional;

/** Stored beside the template chunks so every /world save and physical copy carries its own index. */
public final class WatsonMarkerData extends SavedData {
    static final Codec<WatsonMarkerData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.fieldOf("authored").forGetter((WatsonMarkerData d) -> d.authored),
            BlockPos.CODEC.optionalFieldOf("marker").forGetter(d -> d.marker)
    ).apply(i, WatsonMarkerData::new));
    static final SavedDataType<WatsonMarkerData> TYPE = new SavedDataType<>(
            "cosmicdungeon_watson_marker_v1", () -> new WatsonMarkerData(false, Optional.empty()), CODEC);
    private boolean authored;
    long preparedRun; // Native level objects get a fresh reconciliation after reopening.
    private Optional<BlockPos> marker;

    private WatsonMarkerData(boolean authored, Optional<BlockPos> marker) {
        this.authored = authored;
        this.marker = marker;
    }

    public static WatsonMarkerData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** The indexed position alone never loads a chunk. Callers verify the actual marker once nearby. */
    public Optional<BlockPos> position() {
        return marker;
    }

    public void place(BlockPos pos) {
        authored = true;
        marker = Optional.of(pos.immutable());
        setDirty();
    }

    public void remove(BlockPos pos) {
        if (marker.filter(pos::equals).isPresent()) {
            marker = Optional.empty();
            setDirty();
        }
    }

    public record Site(ServerLevel level, BlockPos pos) {
        public boolean matches(Level actual, BlockPos at) {
            return level == actual && pos.equals(at);
        }
    }

    public static boolean isTemplateLevel(ServerLevel level) {
        var server = level.getServer();
        return DungeonDefinitions.DUNGEON_1.dimensions().stream().anyMatch(key -> server.getLevel(key) == level);
    }

    public static Optional<Site> templateSite(MinecraftServer server) {
        for (var dimension : DungeonDefinitions.DUNGEON_1.dimensions()) {
            var level = server.getLevel(dimension);
            if (level == null) continue;
            var index = get(level);
            if (index.marker.isEmpty()) continue;
            var pos = index.marker.get();
            // A cancelled native placement or a template restore may have rolled the block back.
            if (level.getBlockState(pos).is(net.goui.cosmicdungeon.block.ModBlocks.JOHN_WATSON.get()))
                return Optional.of(new Site(level, pos));
            index.remove(pos);
        }
        return Optional.empty();
    }

    public static Optional<Site> runSite(MinecraftServer server, DungeonRunRegistryData.RunRecord run) {
        if (run == null || !run.dungeonId().equals("dungeon_1") || run.instanceSlot() < 1) return Optional.empty();
        for (var id : run.dungeonDimensionIds()) {
            var level = net.goui.cosmicdungeon.block.custom.ClassSelectorTeleportUtil.resolveLevel(server, id);
            if (level != null && get(level).marker.isPresent()) return Optional.of(new Site(level, get(level).marker.get()));
        }
        return Optional.empty();
    }

    /** Only snapshots made before the marker system can inherit the old command binding. */
    static Optional<Site> initialize(MinecraftServer server, DungeonRunRegistryData.RunRecord run) {
        var site = runSite(server, run);
        if (site.isPresent()) return site;
        var legacy = D1WatsonData.get(server);
        if (!legacy.configured()) return Optional.empty();
        for (var id : run.dungeonDimensionIds()) {
            var level = net.goui.cosmicdungeon.block.custom.ClassSelectorTeleportUtil.resolveLevel(server, id);
            if (level == null || DungeonInstanceSlots.slotOf(level.dimension()).orElse(-1) != run.instanceSlot()
                    || get(level).authored) return Optional.empty();
        }
        var key = legacy.instanceDimension(run);
        if (key == null) return Optional.empty();
        var level = server.getLevel(key);
        get(level).place(legacy.pos());
        return Optional.of(new Site(level, legacy.pos()));
    }
}
