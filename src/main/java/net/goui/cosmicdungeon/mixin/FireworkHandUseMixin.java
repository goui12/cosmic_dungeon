package net.goui.cosmicdungeon.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Defaults and authored rocket subclasses share these two native hand-use paths. */
@Mixin(FireworkRocketItem.class)
abstract class FireworkHandUseMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$blockHandLaunch(UseOnContext context, CallbackInfoReturnable<InteractionResult> result) {
        if (context.getPlayer() != null) result.setReturnValue(InteractionResult.PASS);
    }

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$blockElytraBoost(Level level, Player player, InteractionHand hand,
                                               CallbackInfoReturnable<InteractionResult> result) {
        result.setReturnValue(InteractionResult.PASS);
    }
}
