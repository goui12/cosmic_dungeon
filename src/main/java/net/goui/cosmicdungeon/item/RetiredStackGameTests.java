package net.goui.cosmicdungeon.item;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** Load old container NBT in a test world, then save and load the converted inventory again. */
public final class RetiredStackGameTests {
    private RetiredStackGameTests() {}

    public static void legacy(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess();
        var ops = registry.createSerializationContext(NbtOps.INSTANCE);
        String[] ids = {"gusting_bolt", "shard_of_the_mad_strider", "fang_of_the_brute",
                "gonfalon_of_judification", "ensign_of_the_judicator", "ensign_of_the_judicator"};
        var items = new ListTag();
        for (int i=0; i<ids.length; i++) {
            var stack = new ItemStack(Items.ARROW, 64-i);
            if (i==1 || i==2) stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.SWIFTNESS));
            if (i==5) stack.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
            var tag = (CompoundTag)ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
            tag.putString("id", "cosmicdungeon:" + ids[i]);
            tag.putByte("Slot", (byte)i);
            if (i==0) helper.assertTrue(ItemStack.SINGLE_ITEM_CODEC.parse(ops,tag).getOrThrow().is(Items.ARROW),
                    Component.literal("Single-item fields resolve retired arrows too"));
            items.add(tag);
        }
        var saved = new CompoundTag();
        saved.put("Items", items);
        for (int pass=0; pass<2; pass++) {
            var inventory = NonNullList.withSize(ids.length, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(TagValueInput.create(ProblemReporter.DISCARDING, registry, saved), inventory);
            for (int i=0; i<ids.length; i++) {
                var stack = inventory.get(i);
                helper.assertTrue(stack.getCount()==64-i && stack.is(i==0 ? Items.ARROW : i<3 ? Items.TIPPED_ARROW : Items.PAPER),
                        Component.literal("Preserve saved count and slot for " + ids[i]));
                if (i==1 || i==2) helper.assertTrue(new PotionContents(Potions.SWIFTNESS).equals(stack.get(DataComponents.POTION_CONTENTS)),
                        Component.literal("Tipped arrows keep components"));
                if (i>=3) helper.assertTrue(stack.getHoverName().getString().equals(i==3 ? "Gonfalon of Judification"
                        : i==4 ? "Ensign of the Judicator" : "Keepsake"), Component.literal("Standard names"));
            }
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registry);
            ContainerHelper.saveAllItems(out,inventory);
            saved = out.buildResult();
            helper.assertTrue(!saved.toString().contains("cosmicdungeon:"), Component.literal("Only vanilla IDs are saved"));
        }
        helper.succeed();
    }
}
