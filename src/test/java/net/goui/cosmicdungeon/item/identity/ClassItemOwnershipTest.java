package net.goui.cosmicdungeon.item.identity;
import net.goui.cosmicdungeon.playerclass.api.ClassChestLabel;
import net.goui.cosmicdungeon.playerclass.api.ClassItemEquipmentGuard;


import java.util.UUID;
import net.goui.cosmicdungeon.component.ModDataComponents;
import net.goui.cosmicdungeon.playerclass.api.ClassItemUtil;
import net.goui.cosmicdungeon.economy.pricing.ItemTransferRules;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ClassItemOwnershipTest {
    private static ItemStack authored(int count) {
        var stack = new ItemStack(Items.DIAMOND_SWORD, count);
        ClassItemUtil.attune(stack, "bogatyr", 1, 3, 123);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Unchanged authored sword"));
        stack.setDamageValue(17);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString("authored", "preserve"));
        return stack;
    }
    @Test void classItemTradesWithoutBindingOrRewritingLegacyGear() {
        var stack = authored(1);
        var before = stack.copy();
        assertFalse(ClassItemOwnership.bind(stack, UUID.randomUUID(), "bogatyr"));
        assertTrue(ClassItemOwnership.mayAcquire(stack, UUID.randomUUID(), "judicator"));
        assertTrue(ItemTransferRules.tradeEligible(stack));
        assertFalse(ClassChestLabel.stamp(stack, "judicator"));
        assertEquals("bogatyr", ClassItemEquipmentGuard.getRequiredClass(stack));
        assertTrue(ItemStack.matches(before, stack));
    }
    @Test void chestLabelSurvivesSplitAndNativeCodecWithoutFabricatingTiers() {
        var stack = new ItemStack(Items.ARROW, 30);
        assertTrue(ClassChestLabel.stamp(stack, "venefex"));
        var split = stack.split(7);
        assertFalse(ClassChestLabel.stamp(split, "theurgist"));
        assertFalse(ClassItemOwnership.bind(split, UUID.randomUUID(), "venefex"));
        assertTrue(ClassItemOwnership.mayAcquire(split, UUID.randomUUID(), "theurgist"));
        assertTrue(ItemTransferRules.tradeEligible(split));
        assertFalse(ClassItemUtil.hasAnyAttunementMetadata(split));
        var ops = RegistryOps.create(NbtOps.INSTANCE, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        var restored = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, split).getOrThrow()).getOrThrow();
        assertTrue(ItemStack.matches(split, restored));
        assertEquals("venefex", ClassItemEquipmentGuard.getRequiredClass(restored));
        assertEquals(23, stack.getCount());
        assertEquals(7, restored.getCount());
        var other = new ItemStack(Items.ARROW);
        assertTrue(ClassChestLabel.stamp(other, "theurgist"));
        assertFalse(ItemStack.isSameItemSameComponents(stack, other));
    }
    @Test void ignoreOnlyValidLegacyOwnerForClassGear() {
        var gear = authored(1);
        var owner = UUID.randomUUID();
        CustomData.update(DataComponents.CUSTOM_DATA, gear, tag -> tag.putString(ClassItemOwnership.KEY,owner.toString()));
        assertTrue(ClassItemOwnership.mayAcquire(gear, UUID.randomUUID(), "theurgist"));
        assertEquals(owner, ClassItemOwnership.owner(gear));
        ClassItemUtil.clearAttunement(gear);
        assertFalse(ClassItemOwnership.mayAcquire(gear, UUID.randomUUID(), "theurgist"));
    }
    @Test void componentsStaySharedAndOnlyChestPotionsAreRestricted() {
        var water = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, net.minecraft.world.item.alchemy.Potions.WATER);
        for (var item : java.util.List.of(water, new ItemStack(Items.TURTLE_HELMET),new ItemStack(Items.SPIDER_EYE)))
            assertFalse(ClassChestLabel.stamp(item,"venefex"));
        var potion = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.SPLASH_POTION, net.minecraft.world.item.alchemy.Potions.HARMING);
        assertNull(ClassItemEquipmentGuard.getRequiredClass(potion));
        assertTrue(ClassChestLabel.stamp(potion,"venefex"));
        assertEquals("venefex",ClassItemEquipmentGuard.getRequiredClass(potion));
        assertEquals("venefex",ClassItemEquipmentGuard.getRequiredClass(new ItemStack(net.goui.cosmicdungeon.item.ModItems.PESTIS.get())));
    }
    @Test void malformedOwnerAndMalformedAttunementFailClosed() {
        var stack = authored(1);
        CustomData.update(DataComponents.CUSTOM_DATA, stack,
                tag -> tag.putString(ClassItemOwnership.KEY, "broken"));
        assertFalse(ClassItemOwnership.bind(stack, UUID.randomUUID(), "bogatyr"));
        assertFalse(ClassItemOwnership.mayAcquire(stack, UUID.randomUUID(), "bogatyr"));
        assertEquals("broken", stack.get(DataComponents.CUSTOM_DATA).copyTag().getStringOr(ClassItemOwnership.KEY, ""));
        var malformed = new ItemStack(Items.DIAMOND_SWORD);
        malformed.set(ModDataComponents.CLASS_ATTUNEMENT.get(), "unknown_future_class");
        assertFalse(ClassItemOwnership.mayAcquire(malformed, UUID.randomUUID(), "bogatyr"));
    }
    @Test void loadingAndResavingAnUnopenedChestIsLosslessAndRemovalLabelsOnlyTheTransfer() {
        var block = net.goui.cosmicdungeon.block.ModBlocks.VENEFEX_CHEST.get().defaultBlockState();
        var pos = net.minecraft.core.BlockPos.ZERO;
        var lookup = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var source = new net.goui.cosmicdungeon.block.entity.ClassLockedChestBlockEntity(pos, block);
        var ammo = new ItemStack(Items.ARROW, 30);
        ammo.set(DataComponents.CUSTOM_NAME, Component.literal("Keep the original name"));
        source.setItem(0, ammo);
        source.setItem(1, new ItemStack(Items.NETHER_WART, 5));
        var before = source.saveWithoutMetadata(lookup);
        var chest = new net.goui.cosmicdungeon.block.entity.ClassLockedChestBlockEntity(pos, block);
        chest.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, lookup, before));
        assertEquals(before, chest.saveWithoutMetadata(lookup));
        assertNull(ClassItemEquipmentGuard.getRequiredClass(chest.getItem(0)));
        var taken = chest.removeItem(0, 3);
        assertEquals("venefex", ClassItemEquipmentGuard.getRequiredClass(taken));
        assertEquals("Keep the original name", taken.getHoverName().getString());
        assertEquals(3, taken.getCount());
        assertEquals(27, chest.getItem(0).getCount());
        assertEquals("venefex", ClassItemEquipmentGuard.getRequiredClass(chest.removeItemNoUpdate(0)));
        assertNull(ClassItemEquipmentGuard.getRequiredClass(chest.removeItemNoUpdate(1)));
    }

    @Test void classDropsStillUseProtectedStorageWhileTradeIsAllowed() {
        var stack = authored(1);
        assertFalse(ItemMovementRules.flags(stack).noDrop());
        assertTrue(ItemMovementRules.flags(stack).privateStorage());
        assertTrue(ItemTransferRules.tradeEligible(stack));
    }
    @Test void ordinaryQuestNoDropAndOrdinaryLootKeepTheirRules() {
        var ordinary = new ItemStack(Items.APPLE);
        assertFalse(ClassItemOwnership.bind(ordinary, UUID.randomUUID(), "bogatyr"));
        assertFalse(ItemMovementRules.flags(ordinary).noDrop());
        CustomData.update(DataComponents.CUSTOM_DATA, ordinary, tag -> tag.putBoolean("no_drop", true));
        assertFalse(ItemMovementRules.flags(ordinary).noDrop());
        assertTrue(ItemMovementRules.flags(ordinary).privateStorage());
        assertTrue(ordinary.get(DataComponents.CUSTOM_DATA).copyTag().getBooleanOr("no_drop", false));
    }
}
