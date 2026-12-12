package net.goui.cosmicdungeon.region.client;

import java.util.*;
import net.minecraft.world.phys.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegionWallsTest {
    @Test void eachPlaneIsOneQuadWithNoDiagonalEdges() {
        var planes = new HashSet<String>();
        for (int base = 0; base < 24; base += 4) {
            var corners = new HashSet<Integer>();
            int common = 7, any = 0;
            for (int v = 0; v < 4; v++) {
                int i = RegionWalls.corner(base + v);
                assertTrue(i >= 0 && i < 8 && corners.add(i));
                assertEquals(1, Integer.bitCount(i ^ RegionWalls.corner(base + (v + 1) % 4)));
                common &= i;
                any |= i;
            }
            assertEquals(2, Integer.bitCount(any ^ common));
            assertTrue(planes.add(common + "-" + any));
        }
        assertEquals(6, planes.size());
    }
    @Test void fullyTransparentDefaultAndSolid() {
        assertEquals(0, RegionWalls.alpha(0));
        assertEquals(38, RegionWalls.alpha(15));
        assertEquals(255, RegionWalls.alpha(100));
    }
    @Test void longRegionsRemainVisibleFromInsideAndAlongTheirEdges() {
        var box = new AABB(-9000, 1, -2, 9000, 6, 2);
        assertTrue(RegionWalls.nearby(box, Vec3.ZERO, 128));
        assertTrue(RegionWalls.nearby(box, new Vec3(9128, 4, 2), 128));
        assertFalse(RegionWalls.nearby(box, new Vec3(9129, 4, 2), 128));
    }
}
