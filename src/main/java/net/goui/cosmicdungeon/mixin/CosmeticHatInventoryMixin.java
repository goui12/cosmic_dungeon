package net.goui.cosmicdungeon.mixin;
import net.goui.cosmicdungeon.inventory.BrewingPouchSlot;


import net.goui.cosmicdungeon.inventory.CosmeticHat;
import net.goui.cosmicdungeon.inventory.BrewingFuelSlot;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A real trailing inventory index participates in the existing death, travel and forfeit snapshots. */
@Mixin(Inventory.class)
public abstract class CosmeticHatInventoryMixin {
    @Shadow @Final public Player player;
    @Unique private ItemStack cosmicdungeon$fuel;
    @Unique private net.minecraft.core.NonNullList<ItemStack> cosmicdungeon$pouch;

    // Fresh players can be inspected or saved before Inventory.load or clearContent.
    // Initialize both fields explicitly in the transformed Inventory constructor.
    @Inject(method = "<init>", at = @At("RETURN"))
    private void cosmicdungeon$initBrewingStorage(CallbackInfo state) {
        cosmicdungeon$fuel = ItemStack.EMPTY;
        cosmicdungeon$pouch = net.minecraft.core.NonNullList.withSize(BrewingPouchSlot.SIZE, ItemStack.EMPTY);
    }

    @Unique private boolean cosmicdungeon$extra(int index) {
        return index == CosmeticHat.INVENTORY_INDEX || index == BrewingFuelSlot.INVENTORY_INDEX || BrewingPouchSlot.contains(index);
    }

    @Unique private ItemStack cosmicdungeon$read(int index) {
        if (BrewingPouchSlot.contains(index)) return cosmicdungeon$pouch.get(index - BrewingPouchSlot.FIRST);
        return index == CosmeticHat.INVENTORY_INDEX ? CosmeticHat.get(player) : cosmicdungeon$fuel;
    }

    @Unique private void cosmicdungeon$write(int index, ItemStack stack) {
        if (index == CosmeticHat.INVENTORY_INDEX) CosmeticHat.store(player, stack);
        else if (BrewingPouchSlot.contains(index)) cosmicdungeon$pouch.set(index - BrewingPouchSlot.FIRST, stack);
        else cosmicdungeon$fuel = stack;
    }

    @Inject(method = "getContainerSize", at = @At("RETURN"), cancellable = true)
    private void cosmicdungeon$hatSize(CallbackInfoReturnable<Integer> state) {
        state.setReturnValue(state.getReturnValueI() + 2 + BrewingPouchSlot.SIZE);
    }

    @Inject(method = "getItem", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$getHat(int index, CallbackInfoReturnable<ItemStack> state) {
        if (cosmicdungeon$extra(index)) state.setReturnValue(cosmicdungeon$read(index));
    }

    @Inject(method = "setItem", at = @At("TAIL"))
    private void cosmicdungeon$setHat(int index, ItemStack stack, CallbackInfo state) {
        if (cosmicdungeon$extra(index)) cosmicdungeon$write(index, stack);
    }

    @Inject(method = "removeItem(II)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$splitHat(int index, int quantity, CallbackInfoReturnable<ItemStack> state) {
        if (!cosmicdungeon$extra(index)) return;
        var remaining = cosmicdungeon$read(index).copy();
        var removed = remaining.split(quantity);
        if (!removed.isEmpty()) cosmicdungeon$write(index, remaining);
        state.setReturnValue(removed);
    }

    @Inject(method = "removeItemNoUpdate", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$takeHat(int index, CallbackInfoReturnable<ItemStack> state) {
        if (!cosmicdungeon$extra(index)) return;
        var value = cosmicdungeon$read(index);
        cosmicdungeon$write(index, ItemStack.EMPTY);
        state.setReturnValue(value);
    }

    @Inject(method = "removeItem(Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
    private void cosmicdungeon$removeHatReference(ItemStack stack, CallbackInfo state) {
        if (!stack.isEmpty() && CosmeticHat.get(player) == stack) CosmeticHat.store(player, ItemStack.EMPTY);
        if (cosmicdungeon$fuel == stack) cosmicdungeon$fuel = ItemStack.EMPTY;
        if (!stack.isEmpty()) for (int i = 0; i < BrewingPouchSlot.SIZE; i++)
            if (cosmicdungeon$pouch.get(i) == stack) cosmicdungeon$pouch.set(i, ItemStack.EMPTY);
    }

    @Inject(method = "isEmpty", at = @At("RETURN"), cancellable = true)
    private void cosmicdungeon$hasHat(CallbackInfoReturnable<Boolean> state) {
        if (state.getReturnValueZ() && (!CosmeticHat.get(player).isEmpty() || !cosmicdungeon$fuel.isEmpty()
                || cosmicdungeon$pouch.stream().anyMatch(item -> !item.isEmpty()))) state.setReturnValue(false);
    }

    @Inject(method = "clearContent", at = @At("TAIL"))
    private void cosmicdungeon$clearHat(CallbackInfo state) {
        cosmicdungeon$fuel = ItemStack.EMPTY;
        cosmicdungeon$pouch.clear();
        CosmeticHat.store(player, ItemStack.EMPTY);
    }

    @Inject(method = "dropAll", at = @At("TAIL"))
    private void cosmicdungeon$dropHat(CallbackInfo state) {
        for (int i = 0; i < BrewingPouchSlot.SIZE; i++) {
            var item = cosmicdungeon$pouch.get(i);
            if (!item.isEmpty()) {
                player.drop(item, true, false);
                cosmicdungeon$pouch.set(i, ItemStack.EMPTY);
            }
        }
        if (!cosmicdungeon$fuel.isEmpty()) {
            player.drop(cosmicdungeon$fuel, true, false);
            cosmicdungeon$fuel = ItemStack.EMPTY;
        }
        var hat = CosmeticHat.get(player);
        if (!hat.isEmpty()) {
            player.drop(hat, true, false);
            CosmeticHat.store(player, ItemStack.EMPTY);
        }
    }

    @Inject(method = "save", at = @At("TAIL"))
    private void cosmicdungeon$saveHat(ValueOutput.TypedOutputList<ItemStackWithSlot> output, CallbackInfo state) {
        var hat = CosmeticHat.get(player);
        if (!cosmicdungeon$fuel.isEmpty()) output.add(new ItemStackWithSlot(BrewingFuelSlot.INVENTORY_INDEX, cosmicdungeon$fuel));
        for (int i = 0; i < BrewingPouchSlot.SIZE; i++) {
            var item = cosmicdungeon$pouch.get(i);
            if (!item.isEmpty()) output.add(new ItemStackWithSlot(BrewingPouchSlot.FIRST + i, item));
        }
        if (!hat.isEmpty()) output.add(new ItemStackWithSlot(CosmeticHat.INVENTORY_INDEX, hat));
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void cosmicdungeon$loadHat(ValueInput.TypedInputList<ItemStackWithSlot> input, CallbackInfo state) {
        CosmeticHat.store(player, ItemStack.EMPTY);
        cosmicdungeon$fuel = ItemStack.EMPTY;
        cosmicdungeon$pouch.clear();
        for (var entry : input) {
            if (cosmicdungeon$extra(entry.slot())) cosmicdungeon$write(entry.slot(), entry.stack());
        }
    }
}
