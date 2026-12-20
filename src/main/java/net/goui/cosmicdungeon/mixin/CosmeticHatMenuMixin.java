package net.goui.cosmicdungeon.mixin;
import net.goui.cosmicdungeon.inventory.BrewingPouchSlot;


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
        for (int i = 0; i < BrewingPouchSlot.SIZE; i++) addSlot(new BrewingPouchSlot(inventory, i));
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$unequipHat(Player player, int index, CallbackInfoReturnable<ItemStack> state) {
        if (index < 0 || index >= slots.size()) return;
        var source = slots.get(index);
        if (index >= 9 && index < 45 && net.goui.cosmicdungeon.inventory.BrewingFuelSlot.brewer(player)) {
            var item = source.getItem();
            var target = BrewingPouchSlot.destination(slots, item);
            if (target == null) return;
            var original = item.copy();
            if (moveItemStackTo(item, target.index, target.index + 1, false)) {
                if (item.isEmpty()) source.setByPlayer(ItemStack.EMPTY, original);
                else source.setChanged();
                source.onTake(player, item);
            }
            state.setReturnValue(ItemStack.EMPTY); // handled exactly once, including partial merges
            return;
        }
        if (source instanceof BrewingPouchSlot || source instanceof net.goui.cosmicdungeon.inventory.BrewingFuelSlot) {
            var item = source.getItem();
            var original = item.copy();
            if (source.mayPickup(player) && !item.isEmpty() && moveItemStackTo(item, 9, 45, false)) {
                if (item.isEmpty()) source.setByPlayer(ItemStack.EMPTY, original);
                else source.setChanged();
                source.onTake(player, item);
            }
            state.setReturnValue(ItemStack.EMPTY);
            return;
        }
        if (!(source instanceof CosmeticHat slot)) return;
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
