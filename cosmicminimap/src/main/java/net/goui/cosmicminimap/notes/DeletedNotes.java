package net.goui.cosmicminimap.notes;

import com.mojang.serialization.Codec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Archived dungeon snapshots are immutable. Keep explicit deletions outside their restore boundary. */
final class DeletedNotes extends SavedData {
    private static final Codec<DeletedNotes> CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString)
            .listOf().fieldOf("ids").codec().xmap(DeletedNotes::new, data -> List.copyOf(data.ids));
    private static final SavedDataType<DeletedNotes> TYPE = new SavedDataType<>(
            "cosmicminimap_deleted_notes_v1", DeletedNotes::new, CODEC);
    private final Set<UUID> ids = new HashSet<>();

    DeletedNotes() {}
    private DeletedNotes(List<UUID> source) { ids.addAll(source); }
    static DeletedNotes get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }
    boolean contains(UUID id) { return ids.contains(id); }
    void add(UUID id) {
        if (ids.add(id)) setDirty();
    }
}
