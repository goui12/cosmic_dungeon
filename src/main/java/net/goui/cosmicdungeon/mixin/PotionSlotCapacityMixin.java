package net.goui.cosmicdungeon.mixin;

import net.goui.cosmicdungeon.crafting.PotionStacks;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A legacy cursor's storage allowance belongs to that cursor, never to a matching occupied slot. */
@Mixin(Slot.class)
public abstract class PotionSlotCapacityMixin {
    @Shadow public abstract ItemStack getItem();

    @Inject(method = "getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I", at = @At("RETURN"), cancellable = true)
    private void cosmicdungeon$limitPotionMerge(ItemStack incoming, CallbackInfoReturnable<Integer> result) {
        if (incoming.getCount() <= PotionStacks.LIMIT || !(incoming.getItem() instanceof PotionItem)) return;
        var current = getItem();
        if (!current.isEmpty() && ItemStack.isSameItemSameComponents(current, incoming))
            result.setReturnValue(Math.min(result.getReturnValueI(), current.getMaxStackSize()));
    }
}
