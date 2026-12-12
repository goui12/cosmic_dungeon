package net.goui.cosmicdungeon.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Persistent ordinary slots. No entity references or chunk tickets survive a visibility change. */
final class SpawnerOccupants extends SavedData {
    static final Codec<SpawnerOccupants> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter((SpawnerOccupants data) -> data.dimension),
            Codec.unboundedMap(Codec.STRING, UUIDUtil.CODEC.listOf()).fieldOf("members")
                    .forGetter(SpawnerOccupants::snapshot)
    ).apply(instance, SpawnerOccupants::new));
    private static final SavedDataType<SpawnerOccupants> TYPE = new SavedDataType<>(
            "cosmicdungeon_spawner_occupants_v1", SpawnerOccupants::new, CODEC);

    private String dimension = "";
    private String template;
    private final Map<UUID,String> sources = new HashMap<>();
    private final Map<String,Set<UUID>> members = new HashMap<>();

    SpawnerOccupants() {}
    private SpawnerOccupants(String dimension, Map<String,List<UUID>> stored) {
        this.dimension = dimension;
        stored.forEach((source, ids) -> ids.forEach(id -> claim(source, id)));
        setDirty(false);
    }
    private Map<String,List<UUID>> snapshot() {
        var copy = new HashMap<String,List<UUID>>();
        members.forEach((source, ids) -> copy.put(source, List.copyOf(ids)));
        return copy;
    }

    static SpawnerOccupants get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE).scope(level.dimension().location().toString());
    }
    /** Bind the physical copy before any of its chunks load, including during PREPARING. */
    static void opened(ServerLevel level, String source) {
        level.getDataStorage().computeIfAbsent(TYPE).bind(level.dimension().location().toString(), source);
    }
    SpawnerOccupants bind(String actual, String source) {
        template = source;
        return scope(actual);
    }
    void copiedEntity(net.minecraft.nbt.CompoundTag data) {
        if (template != null && template.equals(data.getStringOr(CosmicSpawnerEntities.DIMENSION,"")))
            data.putString(CosmicSpawnerEntities.DIMENSION,dimension);
    }
    SpawnerOccupants scope(String actual) {
        // A physical run receives its own *copy* of ordinary slots from the matching snapshot.
        // An unrelated dimension's file can never populate the index.
        if (!actual.equals(dimension)) {
            if (!dimension.equals(template)) {
                members.clear();
                sources.clear();
            }
            dimension = actual;
            setDirty();
        }
        return this;
    }
    int count(String source) {
        var ids = members.get(source);
        return ids == null ? 0 : ids.size();
    }
    void claim(String source, UUID id) {
        if (source.equals(sources.get(id))) return;
        release(id);
        sources.put(id, source);
        members.computeIfAbsent(source, ignored -> new HashSet<>()).add(id);
        setDirty();
    }
    void release(UUID id) {
        var source = sources.remove(id);
        if (source == null) return;
        var ids = members.get(source);
        ids.remove(id);
        if (ids.isEmpty()) members.remove(source);
        setDirty();
    }
}
