package net.goui.cosmicdungeon.playerclass.api;

import net.goui.cosmicdungeon.component.ModDataComponents;
import net.goui.cosmicdungeon.playerclass.d1.D1AbilityIdentity;
import net.goui.cosmicdungeon.playerclass.d1.D1AmmunitionCatalog;
import net.goui.cosmicdungeon.playerclass.dragoon.repair.RepairComponents;
import net.goui.cosmicdungeon.potion.PotionOfCompanionshipItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.Potions;

/** A deposit adds one component to the existing stack. No loot, tier or ownership is generated. */
public final class ClassChestLabel {
    private ClassChestLabel() {}

    public static boolean eligible(ItemStack stack) {
        if (stack == null || stack.isEmpty() || RepairComponents.marked(stack)) return false;
        if (stack.is(Items.TURTLE_HELMET)) return false; // Turtle Master reagent
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER)) return false;
        return ClassItemEquipmentGuard.isGuardedEquipment(stack)
                || stack.getItem() instanceof ArrowItem || stack.is(Items.FIREWORK_ROCKET)
                || stack.getItem() instanceof PotionItem || stack.getItem() instanceof PotionOfCompanionshipItem
                || stack.getItem() instanceof ClassBoundItem || D1AbilityIdentity.identify(stack) != null;
    }

    public static String required(ItemStack stack) {
        String id = stack.get(ModDataComponents.CHEST_CLASS.get());
        if (id != null && ClassItemUtil.isPlayableClass(id)) return ClassItemUtil.normalizeClassId(id);
        var ability = D1AmmunitionCatalog.find(D1AbilityIdentity.identify(stack));
        return ability != null && ability.classes().size() == 1 ? ability.classes().iterator().next() : null;
    }

    public static boolean stamp(ItemStack stack, String classId) {
        if (!ClassItemUtil.isPlayableClass(classId) || !eligible(stack)
                || stack.has(ModDataComponents.CHEST_CLASS.get()) || ClassItemUtil.hasAnyAttunementMetadata(stack)) return false;
        String id = ClassItemUtil.normalizeClassId(classId);
        String existing = ClassItemEquipmentGuard.getRequiredClass(stack);
        if (existing != null && !existing.equals(id)) return false;
        var ability = D1AmmunitionCatalog.find(D1AbilityIdentity.identify(stack));
        if (ability != null && !ability.classes().contains(id)) return false;
        stack.set(ModDataComponents.CHEST_CLASS.get(), id);
        return true;
    }

    public static boolean transferable(ItemStack stack) {
        return eligible(stack) && ClassItemEquipmentGuard.getRequiredClass(stack) != null;
    }
}
