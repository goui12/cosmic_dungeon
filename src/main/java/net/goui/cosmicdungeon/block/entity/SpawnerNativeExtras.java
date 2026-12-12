package net.goui.cosmicdungeon.block.entity;

import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;

/** Native SpawnData codecs discard extension keys on their wrappers. Retain those keys separately. */
record SpawnerNativeExtras(CompoundTag selected, CompoundTag choices, HolderLookup.Provider registries) {
    private static final Set<String> NATIVE = Set.of("entity", "custom_spawn_rules", "equipment");

    private static CompoundTag extras(CompoundTag original, Set<String> known) {
        var result = new CompoundTag();
        for (String key : original.keySet()) if (!known.contains(key)) result.put(key, original.get(key));
        return result;
    }

    private static CompoundTag spawnExtras(CompoundTag source) {
        var result = extras(source,NATIVE);
        var equipment = extras(source.getCompoundOrEmpty("equipment"),Set.of("loot_table","slot_drop_chances"));
        var rules = extras(source.getCompoundOrEmpty("custom_spawn_rules"),Set.of("block_light_limit","sky_light_limit"));
        if (!equipment.isEmpty()) result.put("equipment",equipment);
        if (!rules.isEmpty()) result.put("custom_spawn_rules",rules);
        return result;
    }

    static SpawnerNativeExtras capture(CompoundTag source, HolderLookup.Provider registries) {
        var selected = spawnExtras(source.getCompoundOrEmpty("SpawnData"));
        var choices = new CompoundTag();
        if (source.get("SpawnPotentials") instanceof ListTag rows) {
            for (int i = 0; i < rows.size(); i++) {
                var row = (CompoundTag) rows.get(i);
                var addition = extras(row, Set.of("data", "weight"));
                var data = spawnExtras(row.getCompoundOrEmpty("data"));
                if (!data.isEmpty()) addition.put("data", data);
                if (!addition.isEmpty()) choices.put(Integer.toString(i), addition);
            }
        }
        return selected.isEmpty() && choices.isEmpty() ? null : new SpawnerNativeExtras(selected, choices, registries);
    }

    void save(BaseSpawner spawner, ValueOutput output) {
        var temp = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        spawner.save(temp);
        var saved = temp.buildResult();
        var current = saved.getCompoundOrEmpty("SpawnData");
        // A weighted roll can change the selected spawn. An annotation cannot create an
        // equipment table without its required loot_table after that change.
        var annotations = selected.copy();
        for (String field : java.util.List.of("equipment","custom_spawn_rules"))
            if (!current.contains(field)) annotations.remove(field);
        current.merge(annotations);
        // Vanilla selects from this list but does not rotate the list itself. A new configuration recaptures the keys.
        if (saved.get("SpawnPotentials") instanceof ListTag rows)
            for (String index : choices.keySet()) {
                int i = Integer.parseInt(index);
                if (i < rows.size() && rows.get(i) instanceof CompoundTag row)
                    row.merge(choices.getCompoundOrEmpty(index));
            }
        SpawnerTagFields.write(saved, output);
    }
}
