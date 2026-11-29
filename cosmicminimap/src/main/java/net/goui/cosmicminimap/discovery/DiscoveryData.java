package net.goui.cosmicminimap.discovery;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Saved in the physical dimension's data directory, which is retired with its instance. */
final class DiscoveryData extends SavedData {
    private static final SavedDataType<DiscoveryData> TYPE = new SavedDataType<>("cosmicminimap_discovery",
            DiscoveryData::new, CompoundTag.CODEC.xmap(DiscoveryData::read, DiscoveryData::write));
    private final Map<UUID, Tiles> players = new HashMap<>();
    private long run;

    static final class Tiles {
        final Long2ByteOpenHashMap geometry = new Long2ByteOpenHashMap();
        final LongArrayList order = new LongArrayList();

        boolean put(long pos, byte flags) {
            if (geometry.containsKey(pos)) return geometry.put(pos, flags) != flags;
            order.add(pos);
            geometry.put(pos, flags);
            return true;
        }
    }

    static DiscoveryData forRun(ServerLevel level, long runId) {
        var data = level.getDataStorage().computeIfAbsent(TYPE);
        // Fixed legacy dimension slots may be leased again, unlike current generation-scoped dimensions.
        data.selectRun(runId);
        return data;
    }

    void selectRun(long runId) {
        if (run != runId) {
            run = runId;
            players.clear();
            setDirty();
        }
    }

    Tiles forPlayer(UUID player) {
        return players.computeIfAbsent(player, ignored -> new Tiles());
    }

    static DiscoveryData read(CompoundTag root) {
        var data = new DiscoveryData();
        data.run = root.getLongOr("run", 0L);
        for (var record : root.getListOrEmpty("players")) {
            if (!(record instanceof CompoundTag tag)) throw new IllegalArgumentException("Invalid minimap player");
            var owner = UUID.fromString(tag.getStringOr("uuid", ""));
            long[] positions = tag.getLongArray("positions").orElseThrow();
            byte[] flags = tag.getByteArray("geometry").orElseThrow();
            if (positions.length != flags.length) throw new IllegalArgumentException("Incomplete minimap geometry");
            var cells = data.forPlayer(owner);
            for (int i = 0; i < positions.length; i++) cells.put(positions[i], flags[i]);
        }
        return data;
    }

    CompoundTag write() {
        var root = new CompoundTag();
        root.putLong("run", run);
        var records = new ListTag();
        players.forEach((owner, cells) -> {
            var tag = new CompoundTag();
            long[] positions = cells.order.toLongArray();
            byte[] flags = new byte[positions.length];
            for (int i = 0; i < flags.length; i++) flags[i] = cells.geometry.get(positions[i]);
            tag.putString("uuid", owner.toString());
            tag.putLongArray("positions", positions);
            tag.putByteArray("geometry", flags);
            records.add(tag);
        });
        root.put("players", records);
        return root;
    }
}
