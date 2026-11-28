package net.goui.cosmicdungeon.client.developer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class XraySphereTest {
    @Test
    void radiusIncludesSixEndpointsAndExcludesDiagonalCorners() {
        var center = new BlockPos(-32, -10, 16);
        var cut = new XraySphere(center, 5);
        assertTrue(cut.contains(center));
        for (Direction direction : Direction.values()) {
            assertTrue(cut.contains(center.relative(direction, 5)));
            assertFalse(cut.contains(center.relative(direction, 6)));
        }
        assertTrue(cut.contains(center.offset(3, 4, 0)));
        assertFalse(cut.contains(center.offset(3, 4, 1)));
        assertFalse(cut.contains(center.offset(5, 5, 5)));
    }
}
