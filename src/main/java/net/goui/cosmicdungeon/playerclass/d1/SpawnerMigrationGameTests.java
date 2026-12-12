package net.goui.cosmicdungeon.playerclass.d1;

import net.goui.cosmicdungeon.block.entity.*;
import net.goui.cosmicdungeon.dungeon.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.*;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;

/** Actual loaded block entities with saved legacy payloads; no forced/unloaded chunk access. */
public final class SpawnerMigrationGameTests {
    private SpawnerMigrationGameTests(){}
    public static void contexts(GameTestHelper helper){
        try(var f=new CosmicSpawnerGameTests.Fixture(helper,Long.MAX_VALUE-3201)){
            var pos=f.spawner(0,1,2);
            var be=(CosmicSpawnerBlockEntity)f.level.getBlockEntity(pos);
            var image=be.saveWithoutMetadata(f.level.registryAccess());
            image.putInt(CosmicSpawnerBlockEntity.DATA_VERSION_KEY,150);image.putString("SpawnerEntityId","minecraft:zombie");
            image.putString("future_block_field","unchanged");
            var preset=new CompoundTag();preset.putInt("presetVersion",2);preset.putString("entityType","minecraft:zombie");
            var opaque=new CompoundTag();opaque.putString("id","futuremod:unavailable");opaque.putInt("count",1);
            preset.put("eq_mainhand",opaque);preset.putLong("future_preset_field",7123);image.put("SpawnerPreset",preset);
            image.putShort("Delay", (short)43);
            image.putShort("MinSpawnDelay", (short)80);
            image.putShort("MaxSpawnDelay", (short)200);
            var entity=new CompoundTag();entity.putString("id","minecraft:zombie");entity.putString("AuthoredMarker","keep");
            var spawn=new CompoundTag();spawn.put("entity",entity);image.put("SpawnData",spawn);
            spawn.putString("author_annotation","keep");
            var table = new CompoundTag();
            table.putString("loot_table","minecraft:empty");
            table.putString("creator_note","original");
            spawn.put("equipment",table);
            var limits = new CompoundTag();
            limits.putString("creator_note","hidden hallway");
            spawn.put("custom_spawn_rules",limits);
            var weighted=new CompoundTag();weighted.putLong("author_weight",7654L);weighted.putInt("weight",7);weighted.put("data",spawn.copy());
            var choices=new ListTag();choices.add(weighted);image.put("SpawnPotentials",choices);
            be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,f.level.registryAccess(),image));
            var baseline=be.saveWithoutMetadata(f.level.registryAccess());
            f.check("keep".equals(baseline.getCompoundOrEmpty("SpawnData").getStringOr("author_annotation",""))
                    && choices.equals(baseline.get("SpawnPotentials")), "Native codecs must preserve unknown wrapper fields");
            for(var state:java.util.List.of(DungeonRunState.ACTIVE,DungeonRunState.PAUSED,DungeonRunState.PREPARING,DungeonRunState.RESETTING)){
                f.runs.put(f.id,f.runs.get(f.id).withState(state,DungeonResetReason.MANUAL));
                be.onLoad();
                f.check(baseline.equals(be.saveWithoutMetadata(f.level.registryAccess())),"Instance "+state+" does not upgrade old saved data");
            }
            var run=f.runs.remove(f.id);
            try{
                f.check(SpawnerDevelopmentMigration.developmentWorld(f.level),"Fixture now represents the development main world");
                // Simulate a different chunk arriving later with original, unversioned data.
                var late = image.copy();
                late.remove(CosmicSpawnerBlockEntity.DATA_VERSION_KEY);
                var delayed = new CosmicSpawnerBlockEntity(pos, be.getBlockState());
                delayed.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,f.level.registryAccess(),late));
                f.check(!delayed.saveWithoutMetadata(f.level.registryAccess()).contains(CosmicSpawnerBlockEntity.DATA_VERSION_KEY),
                        "An unadmitted chunk cannot advance a missing version");
                delayed.setLevel(f.level);
                delayed.onLoad();
                var migrated = delayed.saveWithoutMetadata(f.level.registryAccess());
                f.check(migrated.getIntOr(CosmicSpawnerBlockEntity.DATA_VERSION_KEY, 0) == CosmicSpawnerBlockEntity.CURRENT_DATA_VERSION
                        && migrated.getIntOr("Delay", 0) == 43 && choices.equals(migrated.get("SpawnPotentials")),
                        "Late development admission upgrades once without resetting progress or alternatives");
                var future = image.copy();
                future.putInt(CosmicSpawnerBlockEntity.DATA_VERSION_KEY, 999);
                var malformed = image.copy();
                malformed.getCompoundOrEmpty("SpawnerPreset").putString("presetVersion", "bad");
                var invalidTable = image.copy();
                invalidTable.getCompoundOrEmpty("SpawnData").put("equipment",new CompoundTag());
                var invalidLight = image.copy();
                var rules = new CompoundTag();
                rules.putInt("block_light_limit", 21);
                invalidLight.getCompoundOrEmpty("SpawnData").put("custom_spawn_rules", rules);
                var wrongType = image.copy();
                wrongType.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("custom_spawn_rules").putString("sky_light_limit","bad");
                var missingWeight = image.copy();
                ((CompoundTag)missingWeight.getListOrEmpty("SpawnPotentials").get(0)).remove("weight");
                for (var original : java.util.List.of(future, malformed, invalidTable, invalidLight, wrongType, missingWeight)) {
                    var raw = original.copy();
                    for (int i = 0; i < 2; i++) {
                        var preserved = new CosmicSpawnerBlockEntity(pos, be.getBlockState());
                        preserved.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, f.level.registryAccess(), raw));
                        preserved.setLevel(f.level);
                        preserved.onLoad();
                        raw = preserved.saveWithoutMetadata(f.level.registryAccess());
                        f.check(preserved.isReadOnly() && raw.equals(original), "Neither version nor opaque data may change");
                    }
                }
                for(int pass=0;pass<2;pass++)try(var timing=new DungeonStartupTiming("native-spawner-reload-pass-"+pass)){
                    be.onLoad();var saved=be.saveWithoutMetadata(f.level.registryAccess());
                    f.check(saved.getIntOr(CosmicSpawnerBlockEntity.DATA_VERSION_KEY,0)==154,"Development version advances");
                    var expected=baseline.copy();expected.putInt(CosmicSpawnerBlockEntity.DATA_VERSION_KEY,154);
                    expected.getCompoundOrEmpty("SpawnerPreset").putInt("presetVersion",net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset.PRESET_VERSION);
                    f.check(expected.equals(saved),"Upgrade changes only version markers; authored settings, weighted data and unknown components survive");
                    // A detached block entity models serialized data from a previously unloaded chunk.
                    var detached=new CosmicSpawnerBlockEntity(pos,be.getBlockState());
                    detached.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,f.level.registryAccess(),saved));
                    f.check(saved.equals(detached.saveWithoutMetadata(f.level.registryAccess())),"Detached old/unloaded data remains lossless before world context");
                    detached.setLevel(f.level);detached.onLoad();
                    f.check(saved.equals(detached.saveWithoutMetadata(f.level.registryAccess())),"Current preset retains opaque components through another native reload");
                    be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,f.level.registryAccess(),saved));
                    timing.success();
                }
            }finally{f.runs.put(f.id,run);}
        }
        helper.succeed();
    }
}
