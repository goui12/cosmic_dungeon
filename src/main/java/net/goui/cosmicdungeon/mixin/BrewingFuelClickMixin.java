package net.goui.cosmicdungeon.mixin;

import net.goui.cosmicdungeon.inventory.BrewingFuelSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A deliberate cursor or hotbar placement converts rods. Native powder clicks retain vanilla semantics. */
@Mixin(AbstractContainerMenu.class)
public abstract class BrewingFuelClickMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$convertRods(int index, int button, ClickType type, Player player, CallbackInfo state) {
        var menu = (AbstractContainerMenu)(Object)this;
        if (index < 0 || index >= menu.slots.size() || !(menu.getSlot(index) instanceof BrewingFuelSlot)) return;
        if (!BrewingFuelSlot.brewer(player)) {
            state.cancel();
            return;
        }
        if (type == ClickType.PICKUP && (button == 0 || button == 1) && menu.getCarried().is(Items.BLAZE_ROD)) {
            var rods = menu.getCarried();
            BrewingFuelSlot.insert(player, rods, button == 1 ? 1 : rods.getCount(), true);
            menu.setCarried(rods);
            state.cancel();
        } else if (type == ClickType.SWAP && (button >= 0 && button < 9 || button == 40)) {
            var rods = player.getInventory().getItem(button);
            if (rods.is(Items.BLAZE_ROD)) {
                BrewingFuelSlot.insert(player, rods, rods.getCount(), true);
                state.cancel();
            }
        }
    }
}
