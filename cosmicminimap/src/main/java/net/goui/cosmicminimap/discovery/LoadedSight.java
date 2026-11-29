package net.goui.cosmicminimap.discovery;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A non-loading world view for one slice of a survey. Missing chunks occlude all sight. */
final class LoadedSight implements BlockGetter {
    static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private final ServerLevel level;
    private final ServerPlayer player;
    private final Vec3 eye;
    private final Vec3 forward;
    private final int chunkX, chunkZ;
    private final LevelChunk[] chunks = new LevelChunk[25];
    private final boolean[] checked = new boolean[25];

    LoadedSight(ServerPlayer player) {
        this.player = player;
        this.level = player.level();
        eye = player.getEyePosition();
        forward = player.getLookAngle();
        chunkX = player.blockPosition().getX() >> 4;
        chunkZ = player.blockPosition().getZ() >> 4;
    }

    private LevelChunk chunk(BlockPos p) {
        int x = (p.getX() >> 4) - chunkX + 2;
        int z = (p.getZ() >> 4) - chunkZ + 2;
        if (x < 0 || z < 0 || x >= 5 || z >= 5) return null;
        int id = z * 5 + x;
        if (!checked[id]) {
            chunks[id] = level.getChunkSource().getChunkNow(chunkX + x - 2, chunkZ + z - 2);
            checked[id] = true;
        }
        return chunks[id];
    }
    @Override public BlockState getBlockState(BlockPos p) {
        var chunk = chunk(p);
        return chunk == null ? Blocks.BARRIER.defaultBlockState() : chunk.getBlockState(p);
    }
    @Override public BlockEntity getBlockEntity(BlockPos p) {
        var chunk = chunk(p);
        return chunk == null ? null : chunk.getBlockEntity(p, LevelChunk.EntityCreationType.CHECK);
    }
    @Override public FluidState getFluidState(BlockPos p) { return getBlockState(p).getFluidState(); }
    @Override public int getHeight() { return level.getHeight(); }
    @Override public int getMinY() { return level.getMinY(); }

    private BlockHitResult trace(Vec3 start, Vec3 end) {
        return clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    private boolean visible(Vec3 end, boolean underfoot) {
        if (!SurveyMath.inSight(end.x - eye.x, end.y - eye.y, end.z - eye.z,
                forward.x, forward.y, forward.z, underfoot)) return false;
        return trace(eye, end).getType() == HitResult.Type.MISS;
    }

    interface Found { void tile(BlockPos position, byte flags); }

    /** Visit actual floor surfaces in this column, including stacked rooms if a line of sight exists. */
    void column(int x, int z, DiscoveryData.Tiles tiles, Found found) {
        int cy = (int) Math.floor(eye.y);
        var floor = new BlockPos.MutableBlockPos(x, cy, z);
        if (chunk(floor) == null) return;
        int low = Math.max(getMinY(), cy - SurveyMath.RANGE - 1);
        int high = Math.min(getMaxY() - 1, cy + SurveyMath.RANGE);
        // Only a solid-to-open transition can be a walkable surface. Test complex non-air shapes too.
        BlockState above = getBlockState(floor.set(x, high + 1, z));
        for (int y = high; y >= low; y--) {
            var state = getBlockState(floor.set(x, y, z));
            if (!state.isAir() && !above.isCollisionShapeFullBlock(this, floor.above()))
                surface(floor, state, tiles, found);
            above = state;
        }
    }

    private void surface(BlockPos floor, BlockState state, DiscoveryData.Tiles tiles, Found found) {
        var collision = state.getCollisionShape(this, floor);
        if (collision.isEmpty()) return;
        // Probe the actual support at its center. Fences/walls with collision taller than one block
        // do not create a phantom walkable cell inside a tall barrier.
        double top = collision.max(Direction.Axis.Y, 0.5, 0.5);
        if (!(top > 0.0 && top <= 1.0)) return;
        BlockPos feet = floor.above();
        Vec3 center = new Vec3(floor.getX() + 0.5, floor.getY() + top + 0.035, floor.getZ() + 0.5);
        Vec3 stance = center.add(0, 0.76, 0);
        if (trace(center, stance).getType() != HitResult.Type.MISS) return;
        boolean own = feet.getX() == player.blockPosition().getX() && feet.getZ() == player.blockPosition().getZ()
                && Math.abs(player.getY() - center.y) < 0.6;
        boolean uncovered = visible(center, own);
        long key = feet.asLong();
        int mask = tiles.geometry.get(key) & 15;
        // A border must itself be visible. Discovering the center never discloses the rear wall of a corner.
        for (int i = 0; i < SIDES.length; i++) {
            var side = SIDES[i];
            double dx = side.getStepX(), dz = side.getStepZ();
            if (!SurveyMath.inSight(stance.x + dx * 0.5 - eye.x, stance.y - eye.y, stance.z + dz * 0.5 - eye.z,
                    forward.x, forward.y, forward.z, own)) continue;
            var hit = trace(stance, stance.add(dx, 0, dz));
            boolean wall = hit.getType() != HitResult.Type.MISS;
            Vec3 sidePoint = wall ? hit.getLocation().add(-dx * 0.025, 0, -dz * 0.025) : stance.add(dx * 0.49, 0, dz * 0.49);
            if (!visible(sidePoint, own)) continue;
            uncovered = true;
            if (wall) mask |= 1 << i;
            else mask &= ~(1 << i);
        }
        if (!uncovered) return;
        if (state.getBlock() instanceof StairBlock) {
            var facing = state.getValue(StairBlock.FACING);
            for (int i = 0; i < SIDES.length; i++) if (SIDES[i] == facing) mask |= (i + 1) << 4;
        }
        found.tile(feet, (byte) mask);
    }
}
