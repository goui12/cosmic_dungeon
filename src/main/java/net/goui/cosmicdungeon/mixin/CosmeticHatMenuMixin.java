package net.goui.cosmicdungeon.mixin;

import net.goui.cosmicdungeon.inventory.CosmeticHat;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryMenu.class)
public abstract class CosmeticHatMenuMixin extends AbstractContainerMenu {
    protected CosmeticHatMenuMixin(MenuType<?> type, int id) { super(type, id); }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cosmicdungeon$addHat(Inventory inventory, boolean active, Player owner, CallbackInfo state) {
        addSlot(new CosmeticHat(inventory));
        addSlot(new net.goui.cosmicdungeon.inventory.BrewingFuelSlot(inventory));
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$unequipHat(Player player, int index, CallbackInfoReturnable<ItemStack> state) {
        if (index < 0 || index >= slots.size() || !(slots.get(index) instanceof CosmeticHat slot)) return;
        var stack = slot.getItem();
        var before = stack.copy();
        if (stack.isEmpty() || !moveItemStackTo(stack, 9, 45, false)) {
            state.setReturnValue(ItemStack.EMPTY);
            return;
        }
        slot.setByPlayer(ItemStack.EMPTY, before);
        slot.onTake(player, stack);
        state.setReturnValue(before);
    }
}
