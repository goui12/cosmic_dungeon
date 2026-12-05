package net.goui.cosmicdungeon.client.screen.crafting;

import java.nio.file.Path;
import java.util.*;
import net.goui.cosmicdungeon.client.VitalityTooltipClient;
import net.goui.cosmicdungeon.effect.VitalityMobEffect;
import net.goui.cosmicdungeon.network.PotionCraftPayloads.*;
import net.goui.cosmicdungeon.playerclass.theurgist.VitalityPotions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.minecraft.world.item.alchemy.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class PotionPaletteFavoritesTest {
    @TempDir Path directory;

    @Test void ranksInheritAStarAcrossRestartsWhileClassProfileAndVariantsStayIndependent() {
        UUID player = UUID.randomUUID();
        String first = VitalityPotions.RANKS.getFirst().targetId(), last = VitalityPotions.RANKS.getLast().targetId();
        var preferences = new PotionFavorites(directory, player, "theurgist");
        preferences.toggle(first);
        preferences.toggle("minecraft:strong_healing_splash");
        var reopened = new PotionFavorites(directory, player, "theurgist");
        for (var rank : VitalityPotions.RANKS) assertTrue(reopened.keys().contains(PotionFavorites.key(rank.targetId())));
        assertTrue(reopened.keys().contains("minecraft:strong_healing_splash"));
        assertFalse(reopened.keys().contains("minecraft:healing_splash"));
        assertTrue(new PotionFavorites(directory, player, "venefex").keys().isEmpty());
        assertTrue(new PotionFavorites(directory, UUID.randomUUID(), "theurgist").keys().isEmpty());
        reopened.toggle(last);
        assertEquals(Set.of("minecraft:strong_healing_splash"), new PotionFavorites(directory, player, "theurgist").keys());
    }

    private static Entry entry(String id, int own, int shared) {
        var materials = shared == 0 ? List.<Material>of() : List.of(
                new Material("potion/minecraft:potion/minecraft:water", 1, own, shared),
                new Material("item/minecraft:nether_wart", 1, own, shared));
        return new Entry(id, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HEALING),
                own, shared, shared == 0 ? 0 : 1, 0, materials);
    }

    @Test void favoritesThenBrewableThenStableFamilyAndVariantApplyOnEveryRefresh() {
        var high = entry(VitalityPotions.RANKS.getLast().targetId(), 0, 0);
        var group = entry("minecraft:healing_splash", 0, 2);
        var own = entry("minecraft:strong_healing_splash", 1, 1);
        var missing = entry("minecraft:fire_resistance_splash", 0, 0);
        var order = List.of(missing, own, high, group);
        var state = new PotionPaletteState();
        state.actions(action -> fail("Preferences must never craft"), request -> {});
        state.ensureOpen();
        state.favorites(Set.of(PotionFavorites.key(VitalityPotions.RANKS.getFirst().targetId())));
        state.receive(new View(1, 1, "theurgist", 1, 20, order));
        assertEquals(List.of(high, group, own, missing), state.entries());
        var changed = entry("minecraft:fire_resistance_splash", 1, 3);
        state.receive(new View(1, 2, "theurgist", 1, 20, List.of(own, changed, group, high)));
        assertEquals(List.of(high, changed, group, own), state.entries());
        state.favorites(Set.of());
        assertEquals(List.of(changed, group, own, high), state.entries());
    }

    @Test void nativeTooltipKeepsOneActualHealthModifierForEveryRank() {
        for (var rank : VitalityPotions.RANKS) {
            var stack = VitalityPotions.splash(rank.level());
            var lines = new ArrayList<Component>();
            lines.add(stack.getHoverName());
            stack.get(DataComponents.POTION_CONTENTS).addToTooltip(Item.TooltipContext.EMPTY, lines::add, TooltipFlag.NORMAL, stack);
            int nativeLines = lines.size();
            var modifier = new AttributeModifier(VitalityMobEffect.MODIFIER, rank.percent() / 100.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            String expected = Attributes.MAX_HEALTH.value().toComponent(modifier, TooltipFlag.NORMAL).getString();
            VitalityTooltipClient.tooltip(new ItemTooltipEvent(stack, null, lines, TooltipFlag.NORMAL, Item.TooltipContext.EMPTY));
            assertEquals(1L, lines.stream().filter(line -> expected.equals(line.getString())).count());
            assertEquals(nativeLines + 1, lines.size());
            assertTrue(lines.getLast().getString().contains("Stronger ranks"));
        }
    }

    @Test void requiredCountsDistinguishPersonalPartialAndSharedStock() {
        String key = "item/minecraft:nether_wart";
        assertEquals(0xFFFF707A, PotionPaletteModel.materialColor(new Material(key, 3, 0, 0)));
        assertEquals(0xFFFFDB66, PotionPaletteModel.materialColor(new Material(key, 3, 2, 2)));
        assertEquals(0xFF77FF69, PotionPaletteModel.materialColor(new Material(key, 3, 3, 8)));
        assertEquals(0xFF73CFFF, PotionPaletteModel.materialColor(new Material(key, 3, 0, 3)));
        assertEquals(0xFF73CFFF, PotionPaletteModel.materialColor(new Material(key, 3, 2, 4)));
    }

    @Test void iconsStayInsideTheCardAtEverySupportedWidthWithDistinctHoverTargets() {
        for (int width : new int[] {320, 426, 640, 854}) {
            for (int count = 1; count <= 18; count++) {
                var layout = PotionPaletteLayout.of(width, 240, (width - 176) / 2, 37, 176, 24, 0, count);
                assertFalse(layout.fuel().intersects(layout.fuelSlot()));
                assertFalse(layout.tiles().isEmpty());
                var tile = layout.tiles().getFirst();
                var card = PotionPaletteLayout.card(tile, count);
                assertEquals(count, card.materials().size());
                for (var cell : card.materials()) {
                    assertTrue(tile.contains(cell.x(), cell.y()));
                    assertTrue(tile.contains(cell.right() - 1, cell.bottom() - 1));
                    assertFalse(cell.intersects(card.star()));
                    assertFalse(cell.intersects(card.name()));
                    assertFalse(cell.intersects(card.variant()));
                    assertEquals(1L, card.materials().stream().filter(cell::intersects).count());
                }
                var last = card.materials().getLast();
                assertEquals(tile.right() - 2, last.right());
                assertEquals(tile.bottom() - 2, last.bottom());
            }
        }
    }
}
