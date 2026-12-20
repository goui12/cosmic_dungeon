package net.goui.cosmicdungeon.client.screen.spawner;

import java.util.List;
import net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset.IntrinsicDropRule.Kind;
import net.goui.cosmicdungeon.block.entity.SpawnerLootStack;
import net.goui.cosmicdungeon.spawner.editor.SpawnerLootDraft.Rule;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Rolls have their own identity. A bottle's item ID alone cannot identify its contents. */
final class SpawnerLootChoices {
    static final List<Item> BOTTLES = List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION);

    private SpawnerLootChoices() {}

    static Rule fromEquipment(ItemStack stack, HolderLookup.Provider registries) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Select equipment first.");
        return new Rule(SpawnerLootState.newId(), BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                1f, Math.min(64, stack.getCount()), Kind.CUSTOM_ADDITION, SpawnerLootStack.encode(stack, registries));
    }

    static Rule select(Rule row, ItemStack selected, HolderLookup.Provider registries) {
        if (selected.isEmpty()) throw new IllegalArgumentException("Select a loot item.");
        String id = BuiltInRegistries.ITEM.getKey(selected.getItem()).toString();
        // Keep a held item's existing custom components when reselecting its ordinary item type.
        if (!BOTTLES.contains(selected.getItem()) && row.itemId().equals(id)) return row;
        CompoundTag template = BOTTLES.contains(selected.getItem())
                ? SpawnerLootStack.encode(selected, registries) : new CompoundTag();
        return new Rule(row.id(), id, row.chance(), row.count(), row.kind(), template);
    }
}
