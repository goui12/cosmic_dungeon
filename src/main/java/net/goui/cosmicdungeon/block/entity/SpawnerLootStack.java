package net.goui.cosmicdungeon.block.entity;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** A loot row may carry the full serialized authored stack, independently of its roll count. */
public final class SpawnerLootStack {
    private SpawnerLootStack() {}

    public static CompoundTag encode(ItemStack stack, HolderLookup.Provider registries) {
        return (CompoundTag) ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE),
                stack.copyWithCount(1)).getOrThrow();
    }

    public static ItemStack resolve(ResourceLocation item, CompoundTag template, HolderLookup.Provider registries) {
        if (template.isEmpty()) return BuiltInRegistries.ITEM.getOptional(item).map(ItemStack::new).orElse(ItemStack.EMPTY);
        return ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), template).result()
                .filter(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(item)).orElse(ItemStack.EMPTY);
    }
}
