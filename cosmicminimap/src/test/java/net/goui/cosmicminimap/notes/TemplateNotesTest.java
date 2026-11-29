package net.goui.cosmicminimap.notes;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.JsonOps;
import net.goui.cosmicminimap.MapContext;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

final class TemplateNotesTest {
    private static final String DUNGEON = "cosmicdungeon:dungeon_1";
    private static final String NETHER = "cosmicdungeon:dungeon_1_nether";
    private static final BlockPos STAIRS = new BlockPos(-25, -13, 143);

    @Test
    void keepsGreedyTextAndIndexesCaseInsensitivelyAcrossTheWholeTemplate() throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String text = "These stairs  lead down to the flooded hall. Turn left!  ";
        var original = new MapNote("WestStairs", DUNGEON, STAIRS,
                StringArgumentType.greedyString().parse(new StringReader(text)));
        var notes = new TemplateNotes();
        assertTrue(notes.add(original));
        assertFalse(notes.add(new MapNote("weststairs", NETHER, STAIRS.above(), "Other text.")));
        assertTrue(notes.add(new MapNote("LowerDoor", NETHER, STAIRS, "Other floor and room.")));
        var restored = TemplateNotes.CODEC.parse(JsonOps.INSTANCE,
                TemplateNotes.CODEC.encodeStart(JsonOps.INSTANCE, notes).getOrThrow()).getOrThrow();

        assertEquals(List.of(original), restored.at(DUNGEON, STAIRS));
        assertEquals(text, restored.at(DUNGEON, STAIRS).getFirst().text());
        assertEquals("LowerDoor", restored.at(NETHER, STAIRS).getFirst().name());
        assertEquals(Optional.of(original), restored.remove("WESTSTAIRS"));
        assertTrue(restored.at(DUNGEON, STAIRS).isEmpty());
        assertFalse(restored.at(NETHER, STAIRS).isEmpty());
        assertTrue(restored.remove("WestStairs").isEmpty());
        assertTrue(restored.add(new MapNote("WESTSTAIRS", DUNGEON, STAIRS.below(), "Moved.")));
        assertTrue(restored.at(DUNGEON, STAIRS).isEmpty());
        assertEquals("Moved.", restored.at(DUNGEON, STAIRS.below()).getFirst().text());
        assertTrue(new TemplateNotes().add(original));
    }

    @Test
    void reconnectRebuildsFromThatPlayersGeometryAndTheCurrentTemplate() {
        var store = new TemplateNotes();
        var west = new MapNote("WestStairs", DUNGEON, STAIRS, "Turn left!");
        var east = new MapNote("EastStairs", DUNGEON, STAIRS.east(24), "Turn right.");
        var nether = new MapNote("NetherSteps", NETHER, STAIRS, "Upper passage.");
        store.add(west);
        store.add(east);
        store.add(nether);

        var annsMap = Set.of(STAIRS);
        var samsMap = Set.of(STAIRS.east(24));
        List<MapNote> delivered = new ArrayList<>();
        store.visitDiscovered(DUNGEON, annsMap::contains, delivered::add);
        assertEquals(List.of(west), delivered);
        delivered.clear();
        store.visitDiscovered(DUNGEON, samsMap::contains, delivered::add);
        assertEquals(List.of(east), delivered);
        delivered.clear();
        store.visitDiscovered(DUNGEON, Set.of()::contains, delivered::add);
        assertTrue(delivered.isEmpty());
        store.remove("wESTsTAIRS");
        store.visitDiscovered(DUNGEON, annsMap::contains, delivered::add);
        assertTrue(delivered.isEmpty());
    }

    @Test
    void indexesMultipleNotesAtOneCellAndRemovesExactlyOne() {
        var notes = new TemplateNotes();
        var a = new MapNote("One", DUNGEON, STAIRS, "one");
        var b = new MapNote("Two", DUNGEON, STAIRS, "two");
        assertTrue(notes.add(a));
        assertTrue(notes.add(b));
        assertEquals(List.of(a, b), notes.at(DUNGEON, STAIRS));
        notes.remove("oNe");
        assertEquals(List.of(b), notes.at(DUNGEON, STAIRS));
    }

    @Test
    void deletedNoteDoesNotReturnFromRestoredTemplateAndItsNameCanBeReused() {
        var deletions = new DeletedNotes();
        var store = new TemplateNotes();
        store.reconcile(deletions);
        var old = new MapNote("Note", DUNGEON, STAIRS, "Old.");
        store.add(old);
        var archived = TemplateNotes.CODEC.encodeStart(JsonOps.INSTANCE, store).getOrThrow();
        store.remove("NOTE");

        var restored = TemplateNotes.CODEC.parse(JsonOps.INSTANCE, archived).getOrThrow();
        restored.reconcile(deletions);
        assertTrue(restored.at(DUNGEON, STAIRS).isEmpty());
        var newer = new MapNote("note", DUNGEON, STAIRS, "New.");
        assertTrue(restored.add(newer));
        var after = TemplateNotes.CODEC.encodeStart(JsonOps.INSTANCE, restored).getOrThrow();
        var again = TemplateNotes.CODEC.parse(JsonOps.INSTANCE, after).getOrThrow();
        again.reconcile(deletions);
        assertEquals(List.of(newer), again.at(DUNGEON, STAIRS));
    }

    @Test
    void reconnectBatchesAndLongNotesRespectTheWireLimit() {
        var ctx = new MapContext(4, "dungeon_1", "physical", DUNGEON);
        var queue = new NoteDelivery.Pending(ctx);
        for (int i = 0; i < 17; i++) queue.add(NoteUpdate.Change.from(
                new MapNote("n" + i, DUNGEON, STAIRS, "short"), false));
        queue.add(NoteUpdate.Change.from(new MapNote("last", DUNGEON, STAIRS, "x".repeat(9000)), false));
        assertEquals(16, queue.takePacket().changes().size());
        assertEquals("n16", queue.takePacket().changes().getFirst().name());
        assertEquals("last", queue.takePacket().changes().getFirst().name());
        assertTrue(queue.empty());
    }

    @Test
    void mixedUpdatesRoundTripWithPunctuationAndNegativeCoordinates() {
        var note = new MapNote("WestStairs", DUNGEON, STAIRS, "A stair, a lock… and a door!  ");
        var packet = new NoteUpdate(12, "cosmicdungeon:dungeon_instance_01",
                List.of(NoteUpdate.Change.from(note, false), new NoteUpdate.Change("Door", STAIRS.below(), Optional.empty())));
        var buf = io.netty.buffer.Unpooled.buffer();
        try {
            NoteUpdate.CODEC.encode(buf, packet);
            assertEquals(packet, NoteUpdate.CODEC.decode(buf));
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }

    @Test
    void staleAddsAndRemovalsCannotUpdateAnotherRunOrPhysicalDimension() {
        var note = new MapNote("WestStairs", DUNGEON, STAIRS, "Turn left!");
        String physical = "cosmicdungeon:dungeon_instance_01";
        var first = new MapContext(1, "dungeon_1", physical, DUNGEON);
        var reused = new MapContext(2, "dungeon_1", physical, DUNGEON);
        var otherFloorWorld = new MapContext(1, "dungeon_1", physical + "_nether", NETHER);
        var batch = new NoteDelivery.Pending(first);
        batch.add(NoteUpdate.Change.from(note, false));
        var add = batch.takePacket();
        batch.add(NoteUpdate.Change.from(note, false));
        batch.add(NoteUpdate.Change.from(note, true));
        var remove = batch.takePacket();
        assertTrue(add.matches(first));
        assertTrue(remove.matches(first));
        assertFalse(add.matches(reused));
        assertFalse(remove.matches(otherFloorWorld));
        assertEquals(Optional.of(note.text()), add.changes().getFirst().text());
        assertEquals(1, remove.changes().size());
        assertTrue(remove.changes().getFirst().text().isEmpty());
        assertTrue(batch.empty());
    }
}
