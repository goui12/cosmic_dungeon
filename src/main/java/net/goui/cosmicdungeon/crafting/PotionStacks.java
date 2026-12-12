package net.goui.cosmicdungeon.crafting;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Native potion limits. Existing stacks never need to be scanned or split on world load. */
@net.neoforged.fml.common.EventBusSubscriber(modid = net.goui.cosmicdungeon.CosmicDungeonMod.MOD_ID)
public final class PotionStacks {
    public static final int LIMIT = 16;
    public static final int WATER = 99;

    @net.neoforged.bus.api.SubscribeEvent
    public static void defaults(net.neoforged.neoforge.event.ModifyDefaultComponentsEvent event) {
        for (var item : java.util.List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION))
            event.modify(item, defaults -> defaults.set(DataComponents.MAX_STACK_SIZE, LIMIT));
    }

    public static int capacity(ItemStack stack) {
        var contents = stack.get(DataComponents.POTION_CONTENTS);
        int limit = stack.is(Items.POTION) && contents != null
                && contents.is(net.minecraft.world.item.alchemy.Potions.WATER) ? WATER : LIMIT;
        // Legacy overfull stacks have no free space. Their allowance falls as bottles are used.
        return Math.max(limit, Math.min(99, stack.getCount()));
    }
    private PotionStacks() {}
    /** Keep the exact selected bottle's authored components; only recipe/container and stack limit change. */
    public static ItemStack brewed(ItemStack source, ItemStack target) {
        if (!(source.is(Items.POTION) || source.is(Items.SPLASH_POTION) || source.is(Items.LINGERING_POTION)))
            throw new IllegalArgumentException("Expected a potion source");
        var result = source.transmuteCopy(target.getItem(), 1);
        result.set(DataComponents.POTION_CONTENTS, target.get(DataComponents.POTION_CONTENTS));
        return crafted(result);
    }
    public static ItemStack crafted(ItemStack single) {
        if (single.isEmpty() || single.getCount() != 1
                || !(single.is(Items.POTION) || single.is(Items.SPLASH_POTION) || single.is(Items.LINGERING_POTION)))
            throw new IllegalArgumentException("Expected one newly crafted potion");
        var result = single.copy();
        result.set(DataComponents.MAX_STACK_SIZE, LIMIT);
        return result;
    }
}
