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

    static SpawnerNativeExtras capture(CompoundTag source, HolderLookup.Provider registries) {
        var selected = extras(source.getCompoundOrEmpty("SpawnData"), NATIVE);
        var choices = new CompoundTag();
        if (source.get("SpawnPotentials") instanceof ListTag rows) {
            for (int i = 0; i < rows.size(); i++) {
                var row = (CompoundTag) rows.get(i);
                var addition = extras(row, Set.of("data", "weight"));
                var data = extras(row.getCompoundOrEmpty("data"), NATIVE);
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
        saved.getCompoundOrEmpty("SpawnData").merge(selected);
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
