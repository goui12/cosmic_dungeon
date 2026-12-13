package net.goui.cosmicdungeon.block.entity;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static net.goui.cosmicdungeon.block.entity.EncounterSettings.*;

class EncounterSettingsTest {
    @Test void compareDisplayedPercentagesAndAbsentTargets() {
        for (int pct : new int[]{0, 5, 100}) {
            for (var op : Operator.values()) {
                var r = new Rule(Condition.TARGET, op, pct, "minecraft:slowness", Mode.LIFE, 12);
                assertFalse(r.matches(99, -1));
                assertEquals(op == Operator.EQ || op == Operator.LE || op == Operator.GE, r.matches(99, pct));
            }
        }
        var missing = new Rule(Condition.MISSING, Operator.GT, 95, "minecraft:strength", Mode.EDGE, 3);
        assertFalse(missing.matches(5, -1));
        assertTrue(missing.matches(3, -1));
    }

    @Test void roundTripAndRejectLossyOrFutureFields() {
        var d = new Debuff("minecraft:slowness", 1, 5, 12, true, 8);
        var r = new Rule(Condition.TARGET, Operator.LE, 50, d.id(), Mode.REPEAT, 12);
        for (long trace : new long[]{-1, 0, 25, Long.MAX_VALUE}) {
            var settings = new EncounterSettings(trace,"minecraft:flame", List.of(d), List.of(r));
            var tag = settings.save();
            assertEquals(settings, EncounterSettings.read(tag));
            tag.putDouble("trace", 0.1);
            assertThrows(IllegalArgumentException.class, () -> EncounterSettings.read(tag));
            tag.putLong("trace", -1);
            assertThrows(IllegalArgumentException.class, () -> EncounterSettings.read(tag));
            tag.putLong("trace", 5);
            tag.putString("future", "preserve");
            assertThrows(IllegalArgumentException.class, () -> EncounterSettings.read(tag));
        }
    }
}
