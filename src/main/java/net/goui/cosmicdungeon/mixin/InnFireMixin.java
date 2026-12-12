package net.goui.cosmicdungeon.mixin;

import net.goui.cosmicdungeon.npc.inn.InnData;
import net.goui.cosmicdungeon.protection.RegionEnvironment;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireBlock.class)
public abstract class InnFireMixin {
    @Inject(method="checkBurnOut",at=@At("HEAD"),cancellable=true)
    private void cosmicdungeon$noBurn(Level level,BlockPos pos,int chance,RandomSource random,int age,Direction face,CallbackInfo ci){
        if(level instanceof ServerLevel server && (InnData.get(server.getServer()).contains(server,pos) || !RegionEnvironment.allows(server, pos, "burn")))ci.cancel();
    }
    @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean cosmicdungeon$noIgnition(ServerLevel level,BlockPos pos,BlockState state,int flags){
        if (InnData.get(level.getServer()).contains(level,pos)) return false;
        // Existing fire may age normally. New fire is decided at the destination.
        if (!level.getBlockState(pos).is(net.minecraft.tags.BlockTags.FIRE)
                && !RegionEnvironment.allows(level, pos, "spread")) return false;
        return level.setBlock(pos,state,flags);
    }

    @Redirect(method="checkBurnOut",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean cosmicdungeon$burnWithoutSpread(Level level, BlockPos pos, BlockState state, int flags) {
        if (level instanceof ServerLevel server && !RegionEnvironment.allows(server, pos, "spread"))
            return level.removeBlock(pos, false);
        return level.setBlock(pos, state, flags);
    }
}
