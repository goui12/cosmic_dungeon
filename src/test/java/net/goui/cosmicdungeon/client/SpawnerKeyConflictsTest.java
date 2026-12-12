package net.goui.cosmicdungeon.client;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SpawnerKeyConflictsTest {
    private static final List<String> DEFAULTS = List.of("kp1", "kp2", "kp3", "kp4", "kp5");

    @Test void repairsFourEqualsKeysOnLoadAndLeavesSilverfishAlone() {
        var reset = SpawnerKeyConflicts.resets(List.of("silverfish", "=", "=", "=", "="), DEFAULTS, Set.of(), -1);
        assertArrayEquals(new int[]{1, 2, 3, 4}, reset.stream().toArray());
    }

    @Test void changingOnlyTheConflictingSlotDoesNotTakeOverTheOriginalSlot() {
        var reset = SpawnerKeyConflicts.resets(List.of("q", "q", "", "", "h"), DEFAULTS, Set.of(), 1);
        assertArrayEquals(new int[]{1}, reset.stream().toArray());
    }

    @Test void followsDefaultCollisionsButDoesNotResetUnrelatedActionsOrUnboundKeys() {
        var reset = SpawnerKeyConflicts.resets(List.of("other", "kp1", "kp2", "kp3", "free"),
                DEFAULTS, Set.of("other", "kp1"), 0);
        assertArrayEquals(new int[]{0, 1, 2, 3}, reset.stream().toArray());
        assertTrue(SpawnerKeyConflicts.resets(List.of("kp1", "", "", "free", "kp5"),
                DEFAULTS, Set.of("kp1"), 0).isEmpty());
    }

    @Test void allThreeSlotCombinationsEndWithDistinctBoundPresets() {
        var values = List.of("", "kp1", "kp2", "kp3", "A", "B");
        for (String a : values) for (String b : values) for (String c : values) {
            for (int changed = -1; changed <= 2; changed++) {
                var after = new ArrayList<>(List.of(a, b, c));
                var undo = SpawnerKeyConflicts.resets(after, DEFAULTS.subList(0, 3), Set.of("B"), changed);
                undo.stream().forEach(i -> after.set(i, DEFAULTS.get(i)));
                after.removeIf(String::isEmpty);
                assertEquals(after.size(), new HashSet<>(after).size(), after.toString());
            }
        }
    }
}
