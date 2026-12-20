package net.goui.cosmicdungeon.mixin;

import net.goui.cosmicdungeon.door.DoorRedstoneBlocker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DoorBlock.class)
public abstract class LockedDoorPowerMixin {
    @Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$ignoreLockedPower(BlockState state, Level level, BlockPos pos,
            Block neighbor, Orientation orientation, boolean movedByPiston, CallbackInfo ci) {
        if (level instanceof ServerLevel server && DoorRedstoneBlocker.locked(server, pos, state)) ci.cancel();
    }
}
