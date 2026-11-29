package net.goui.cosmicminimap.notes;

import net.goui.cosmicminimap.client.DrawMapNotesEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/** A player's discovered markers, indexed by floor and occupied chunk. Only intersecting buckets render. */
final class NoteMarkers {
    private static final class Floor {
        final NavigableMap<Integer, Column> columns = new TreeMap<>();
    }
    private static final class Column {
        final NavigableMap<Integer, List<NoteUpdate.Change>> rows = new TreeMap<>();
    }

    private final Map<String, NoteUpdate.Change> byName = new HashMap<>();
    private final NavigableMap<Integer, Floor> floors = new TreeMap<>();

    void apply(NoteUpdate.Change change) {
        String key = MapNote.key(change.name());
        var old = byName.remove(key);
        if (old != null) remove(old);
        if (change.text().isEmpty()) return;
        byName.put(key, change);
        var p = change.pos();
        floors.computeIfAbsent(p.getY(), ignored -> new Floor()).columns
                .computeIfAbsent(p.getX() >> 4, ignored -> new Column()).rows
                .computeIfAbsent(p.getZ() >> 4, ignored -> new ArrayList<>()).add(change);
    }

    private void remove(NoteUpdate.Change old) {
        var p = old.pos();
        int x = p.getX() >> 4, z = p.getZ() >> 4;
        var floor = floors.get(p.getY());
        var column = floor.columns.get(x);
        var markers = column.rows.get(z);
        markers.remove(old);
        if (markers.isEmpty()) column.rows.remove(z);
        if (column.rows.isEmpty()) floor.columns.remove(x);
        if (floor.columns.isEmpty()) floors.remove(p.getY());
    }

    void collect(DrawMapNotesEvent view, List<NoteUpdate.Change> result) {
        int minX = view.minChunkX(), maxX = view.maxChunkX();
        floors.forEach((y, floor) -> {
            int minZ = view.minChunkZ(y), maxZ = view.maxChunkZ(y);
            for (var column : floor.columns.subMap(minX, true, maxX, true).values()) {
                for (var row : column.rows.subMap(minZ, true, maxZ, true).values()) result.addAll(row);
            }
        });
    }

    void clear() {
        byName.clear();
        floors.clear();
    }
    boolean empty() { return byName.isEmpty(); }
}
