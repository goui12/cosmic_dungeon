package net.goui.cosmicdungeon.mixin;

import net.goui.cosmicdungeon.inventory.CosmeticHat;
import net.goui.cosmicdungeon.item.identity.ClassItemOwnership;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class CreativeHatSlotMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleSetCreativeModeSlot", at = @At("TAIL"))
    private void cosmicdungeon$creativeHat(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo state) {
        int index = packet.slotNum();
        var menu = player.inventoryMenu;
        if (index <= 45 || index >= menu.slots.size() || !player.hasInfiniteMaterials()
                || !(menu.getSlot(index) instanceof CosmeticHat hat)) return;
        var stack = packet.itemStack();
        if (!stack.isEmpty() && (!stack.isItemEnabled(player.level().enabledFeatures()) || stack.getCount() != 1
                || !hat.mayPlace(stack) || !ClassItemOwnership.mayAcquire(player, stack))) {
            menu.sendAllDataToRemote();
            return;
        }
        hat.setByPlayer(stack);
        menu.setRemoteSlot(index, stack);
        menu.broadcastChanges();
    }
}
