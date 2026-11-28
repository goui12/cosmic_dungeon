package net.goui.cosmicdungeon.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.goui.cosmicdungeon.client.developer.DeveloperViewClient;
import net.goui.cosmicdungeon.client.developer.XraySphere;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only alter the section compiler's snapshot. The client world's blocks remain available for collision and picking. */
@Mixin(RenderSectionRegion.class)
public abstract class DeveloperTerrainMixin {
    @Shadow @Final private Level level;
    @Unique private XraySphere cosmicdungeon$cutaway;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cosmicdungeon$captureCutaway(CallbackInfo ci) {
        cosmicdungeon$cutaway = DeveloperViewClient.forRegion(level);
    }

    @ModifyReturnValue(method = "getBlockState", at = @At("RETURN"))
    private BlockState cosmicdungeon$cutBlock(BlockState state, BlockPos pos) {
        return cosmicdungeon$cutaway != null && cosmicdungeon$cutaway.contains(pos)
                ? Blocks.AIR.defaultBlockState() : state;
    }

    @ModifyReturnValue(method = "getFluidState", at = @At("RETURN"))
    private FluidState cosmicdungeon$cutFluid(FluidState state, BlockPos pos) {
        return cosmicdungeon$cutaway != null && cosmicdungeon$cutaway.contains(pos)
                ? Fluids.EMPTY.defaultFluidState() : state;
    }
}
