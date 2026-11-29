package net.goui.cosmicminimap.notes;

import com.mojang.serialization.Codec;
import net.goui.cosmicdungeon.dungeon.DungeonDefinition;
import net.goui.cosmicdungeon.dungeon.DungeonDefinitions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Stored in the primary template dimension, which the existing snapshot/save code includes.
 * Run copies always consult the live template, so an older copy cannot resurrect a deleted note. */
final class TemplateNotes extends SavedData {
    static final Codec<TemplateNotes> CODEC = MapNote.CODEC.listOf().fieldOf("notes").codec()
            .xmap(TemplateNotes::new, store -> List.copyOf(store.byName.values()));
    private static final SavedDataType<TemplateNotes> TYPE = new SavedDataType<>(
            "cosmicminimap_template_notes_v1", TemplateNotes::new, CODEC);

    private final Map<String, MapNote> byName = new LinkedHashMap<>();
    private final Map<String, Map<BlockPos, List<MapNote>>> byLocation = new HashMap<>();

    private DeletedNotes checkedDeletions;

    TemplateNotes() {}

    private TemplateNotes(List<MapNote> notes) {
        for (MapNote note : notes) index(note);
    }

    static Optional<TemplateNotes> forDungeon(MinecraftServer server, String id) {
        return DungeonDefinitions.byId(id).map(DungeonDefinition::primaryDimension)
                .map(server::getLevel).map(level -> {
                    var notes = level.getDataStorage().computeIfAbsent(TYPE);
                    if (notes.checkedDeletions == null) notes.reconcile(DeletedNotes.get(server));
                    return notes;
                });
    }

    // Runs once for each loaded/replaced template store, including a developer snapshot restore.
    void reconcile(DeletedNotes deletions) {
        checkedDeletions = deletions;
        for (var note : List.copyOf(byName.values())) {
            if (deletions.contains(note.id())) remove(note.name());
        }
    }

    private boolean index(MapNote note) {
        if (byName.putIfAbsent(MapNote.key(note.name()), note) != null) return false;
        byLocation.computeIfAbsent(note.dimension(), ignored -> new HashMap<>())
                .computeIfAbsent(note.pos(), ignored -> new ArrayList<>()).add(note);
        return true;
    }

    boolean add(MapNote note) {
        if (!index(note)) return false;
        setDirty();
        return true;
    }

    Optional<MapNote> remove(String name) {
        var note = byName.remove(MapNote.key(name));
        if (note == null) return Optional.empty();
        if (checkedDeletions != null) checkedDeletions.add(note.id());
        var positions = byLocation.get(note.dimension());
        var at = positions.get(note.pos());
        at.remove(note);
        if (at.isEmpty()) positions.remove(note.pos());
        if (positions.isEmpty()) byLocation.remove(note.dimension());
        setDirty();
        return Optional.of(note);
    }

    void visitDiscovered(String dimension, Predicate<BlockPos> discovered, Consumer<MapNote> visitor) {
        for (var note : byName.values()) {
            if (note.dimension().equals(dimension) && discovered.test(note.pos())) visitor.accept(note);
        }
    }

    List<MapNote> at(String dimension, BlockPos pos) {
        var positions = byLocation.get(dimension);
        return positions == null ? List.of() : positions.getOrDefault(pos, List.of());
    }
}
