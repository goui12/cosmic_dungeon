package net.goui.cosmicdungeon.door;

import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.block.entity.SpawnerDevelopmentMigration;
import net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Check the door receiving the power update, before vanilla changes OPEN. */
public final class DoorRedstoneBlocker {
    private DoorRedstoneBlocker() {}

    static boolean testing(ServerPlayer player) {
        return AccessPolicy.isDeveloper(player) && player.level() instanceof ServerLevel level
                && DungeonInstanceSlots.slotOf(level.dimension()).isEmpty()
                && SpawnerDevelopmentMigration.developmentWorld(level);
    }

    public static boolean locked(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        return DoorLockData.get(level).getLock(level, lower) != null;
    }
}
