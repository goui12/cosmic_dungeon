package net.goui.cosmicdungeon.mixin.client;

import net.goui.cosmicdungeon.client.AmmoKeybindClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Minecraft.class)
public abstract class AmmoReloadInputMixin {
    @Redirect(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;releaseUsingItem(Lnet/minecraft/world/entity/player/Player;)V"))
    private void cosmicdungeon$releaseManualDraw(MultiPlayerGameMode gameMode, Player player) {
        if (!AmmoKeybindClient.maintainReload()) gameMode.releaseUsingItem(player);
    }
}
