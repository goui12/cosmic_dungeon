package net.goui.cosmicdungeon.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CosmicSpawnerIntrinsicDropEvents {
    private CosmicSpawnerIntrinsicDropEvents() {}

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel sl)) return;
        var snapshot = CosmicSpawnerEntityIntrinsicDropData.readRules(event.getEntity());
        if (snapshot.isEmpty() && event.getEntity().getTags().stream()
                .noneMatch(tag -> CosmicSpawnerEntities.position(tag) != null)) return;
        var rules = snapshot.orElseGet(() -> findRulesFromSpawnerBlock(sl, event));
        if (snapshot.isPresent() && event.getEntity().getPersistentData()
                .getCompoundOrEmpty(CosmicSpawnerEntityIntrinsicDropData.ROOT_KEY).getIntOr("version", 0) < CosmicSpawnerEntityIntrinsicDropData.DATA_VERSION) {
            // Old snapshots captured intrinsic rolls only. A loaded source can still identify its authored gear.
            Map<String, CosmicSpawnerPreset.IntrinsicDropRule> merged = new LinkedHashMap<>(rules);
            findRulesFromSpawnerBlock(sl,event).forEach((id,rule) -> {
                if (id.startsWith("legacy_gear_") && !rule.template().isEmpty()) merged.putIfAbsent(id,rule);
            });
            rules = merged;
        }
        event.getDrops().clear(); // Includes equipment, rare/special loot and other native drops.
        rollConfiguredIntrinsicDrops(sl, event, rules);
        event.getDrops().removeIf(e -> e.getItem().isEmpty());
    }

    private static Map<String, CosmicSpawnerPreset.IntrinsicDropRule> findRulesFromSpawnerBlock(ServerLevel sl, LivingDropsEvent event) {
        for (String tag : event.getEntity().getTags()) {
            BlockPos pos = CosmicSpawnerEntities.position(tag);
            if (pos == null || !sl.hasChunkAt(pos)) continue;
            if (!(sl.getBlockEntity(pos) instanceof CosmicSpawnerBlockEntity be)) continue;
            CosmicSpawnerPreset preset = be.getSpawnerPreset();
            if (preset != null && !preset.getConfiguredIntrinsicDropRules().isEmpty()) return new LinkedHashMap<>(preset.getConfiguredIntrinsicDropRules());
        }
        return Map.of();
    }

    private static void rollConfiguredIntrinsicDrops(ServerLevel sl, LivingDropsEvent event, Map<String, CosmicSpawnerPreset.IntrinsicDropRule> rules) {
        for (CosmicSpawnerPreset.IntrinsicDropRule rule : rules.values()) {
            float chance = Math.max(0f, Math.min(1f, rule.chance()));
            if (!(chance > 0f) || sl.random.nextFloat() >= chance) continue;
            var template = SpawnerLootStack.resolve(rule.itemId(), rule.template(), sl.registryAccess());
            if (template.isEmpty()) continue;
            int remaining = CosmicSpawnerPreset.clampCount(rule.count());
            int max = Math.max(1, template.getMaxStackSize());
            while (remaining > 0) {
                int stackCount = Math.min(max, remaining);
                remaining -= stackCount;
                ItemStack stack = template.copyWithCount(stackCount);
                if (!stack.isEmpty()) event.getDrops().add(new ItemEntity(sl, event.getEntity().getX(), event.getEntity().getY(), event.getEntity().getZ(), stack));
            }
        }
    }

}
