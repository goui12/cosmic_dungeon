package net.goui.cosmicdungeon.client.screen.spawner;

import java.util.List;
import net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset;
import net.goui.cosmicdungeon.block.entity.SpawnerLootStack;
import net.goui.cosmicdungeon.potion.ModPotions;
import net.goui.cosmicdungeon.spawner.editor.SpawnerLootConfig;
import net.goui.cosmicdungeon.spawner.editor.SpawnerLootDraft;
import net.goui.cosmicdungeon.spawner.editor.SpawnerLootDraft.Rule;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.storage.TagValueInput;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpawnerLootChoicesTest {
    private final RegistryAccess registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private ItemStack resolve(Rule rule) {
        return SpawnerLootStack.resolve(ResourceLocation.parse(rule.itemId()), rule.template(), registries);
    }

    @Test void equipmentCopiesAreDetachedAndEachActionOwnsOneRoll() {
        var draft = new SpawnerLootState(SpawnerLootDraft.Snapshot.empty(), SpawnerLootDraft.unchanged());
        for (var item : List.of(Items.DIAMOND_SWORD, Items.SHIELD, Items.IRON_BOOTS)) {
            var stack = new ItemStack(item);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("Vault relic"));
            stack.setDamageValue(7);
            var original = stack.copy();
            var rule = SpawnerLootChoices.fromEquipment(stack, registries);
            assertTrue(ItemStack.matches(original, stack));
            assertEquals(1f, rule.chance());
            assertEquals(1, rule.count());
            stack.setDamageValue(9);
            assertTrue(ItemStack.matches(original, resolve(rule)));
            assertTrue(draft.save(rule));
        }
        var repeated = new ItemStack(Items.ARROW, 79);
        var cancelled = SpawnerLootChoices.fromEquipment(repeated, registries);
        assertEquals(64, cancelled.count());
        assertEquals(79, repeated.getCount());
        assertEquals(3, draft.rules().size());
        assertNotEquals(cancelled.id(), SpawnerLootChoices.fromEquipment(repeated, registries).id());
        assertThrows(IllegalArgumentException.class, () -> SpawnerLootChoices.fromEquipment(ItemStack.EMPTY, registries));
    }

    @Test void twoHarmVariantsPersistSeparatelyAndReplacingOnePreservesItsRoll() {
        var vanilla = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HARMING);
        var direct = PotionContents.createItemStack(Items.SPLASH_POTION, ModPotions.THROWABLE_HARM);
        var base = SpawnerLootChoices.fromEquipment(vanilla, registries);
        var first = new Rule(base.id(), base.itemId(), .25f, 3, base.kind(), base.template());
        var second = SpawnerLootChoices.select(SpawnerLootChoices.fromEquipment(vanilla, registries), direct, registries);
        assertEquals(first.itemId(), second.itemId());
        assertNotEquals(first.template(), second.template());
        var draft = new SpawnerLootState(SpawnerLootDraft.Snapshot.empty(), SpawnerLootDraft.unchanged());
        assertTrue(draft.save(first));
        assertTrue(draft.save(second));
        var data = SpawnerLootConfig.patch(new CompoundTag(), "minecraft:zombie", draft.draft(), registries);
        var reloaded = CosmicSpawnerPreset.load(TagValueInput.create(ProblemReporter.DISCARDING, registries,
                data.getCompoundOrEmpty("SpawnerPreset")));
        for (var row : List.of(first, second)) {
            var saved = reloaded.getConfiguredIntrinsicDropRule(row.id());
            assertEquals(row.chance(), saved.chance());
            assertEquals(row.count(), saved.count());
            assertTrue(ItemStack.matches(row == first ? vanilla : direct,
                    SpawnerLootStack.resolve(saved.itemId(), saved.template(), registries)));
        }
        for (var bottle : SpawnerLootChoices.BOTTLES) {
            var healing = PotionContents.createItemStack(bottle, Potions.HEALING);
            var changed = SpawnerLootChoices.select(first, healing, registries);
            assertTrue(draft.save(changed));
            assertTrue(ItemStack.matches(healing, resolve(draft.rules().getFirst())));
            assertEquals(second, draft.rules().get(1));
            assertEquals(first.id(), changed.id());
            assertEquals(.25f, changed.chance());
            assertEquals(3, changed.count());
        }
    }
}
