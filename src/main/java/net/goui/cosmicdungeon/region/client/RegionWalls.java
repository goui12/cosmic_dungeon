package net.goui.cosmicdungeon.region.client;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Corner bits select high X, Y and Z respectively. One quad per face with culling disabled. */
final class RegionWalls {
    private RegionWalls() {}
    private static final int[] CORNERS = {
        0, 4, 6, 2, 1, 3, 7, 5, 0, 1, 5, 4,
        2, 6, 7, 3, 0, 2, 3, 1, 4, 5, 7, 6
    };
    static int corner(int vertex) { return CORNERS[vertex]; }
    static int alpha(int percent) { return Math.round(Math.clamp(percent, 0, 100) * 2.55f); }

    static boolean nearby(AABB box, Vec3 eye, int radius) {
        return box.maxX >= eye.x - radius && box.minX <= eye.x + radius
                && box.maxZ >= eye.z - radius && box.minZ <= eye.z + radius;
    }
}
