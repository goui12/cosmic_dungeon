package net.goui.cosmicdungeon.inventory;

import java.util.*;
import net.goui.cosmicdungeon.crafting.PotionRecipeCatalog;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BrewingPouchSlotTest {
    @Test void everyRecipeHasAStableSlotAndPowderOnlyUsesFuel() {
        var catalog = PotionRecipeCatalog.classRecipes(FeatureFlags.DEFAULT_FLAGS);
        var venefex = BrewingPouchSlot.components(catalog, "venefex");
        var theurgist = BrewingPouchSlot.components(catalog, "theurgist");
        assertTrue(venefex.containsAll(List.of(Items.POTION, Items.SPIDER_EYE, Items.FERMENTED_SPIDER_EYE, Items.GLISTERING_MELON_SLICE)));
        assertTrue(theurgist.containsAll(List.of(Items.POTION, Items.TURTLE_HELMET, Items.GHAST_TEAR, Items.GOLDEN_CARROT)));
        assertFalse(venefex.contains(Items.TURTLE_HELMET));
        assertFalse(BrewingPouchSlot.ITEMS.contains(Items.BLAZE_POWDER));
        assertEquals(BrewingPouchSlot.SIZE, new HashSet<>(BrewingPouchSlot.ITEMS).size());
        assertTrue(BrewingPouchSlot.ITEMS.containsAll(venefex));
        assertTrue(BrewingPouchSlot.ITEMS.containsAll(theurgist));
    }

    @Test void visitEverySlotOnceStartingWithThePouch() {
        int size = BrewingPouchSlot.FIRST + BrewingPouchSlot.SIZE;
        var order = java.util.stream.IntStream.range(0, size).map(i -> BrewingPouchSlot.brewingIndex(i,size)).boxed().toList();
        assertEquals(size, new HashSet<>(order).size());
        assertEquals(BrewingFuelSlot.INVENTORY_INDEX, order.getFirst());
        assertEquals(0, order.get(BrewingPouchSlot.SIZE + 1));
    }
}
