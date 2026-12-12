package net.goui.cosmicdungeon.mixin;

import net.goui.cosmicdungeon.crafting.PotionStacks;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;

/** NeoForge's stack-sensitive limit is shared by menus, storage, pickup and strict codecs. */
@Mixin(PotionItem.class)
public abstract class PotionCapacityMixin extends Item {
    protected PotionCapacityMixin(Properties props) { super(props); }

    @Override public int getMaxStackSize(ItemStack stack) {
        if (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION))
            return PotionStacks.capacity(stack);
        return super.getMaxStackSize(stack);
    }
}
