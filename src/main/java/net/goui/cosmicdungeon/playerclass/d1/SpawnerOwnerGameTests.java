package net.goui.cosmicdungeon.playerclass.d1;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import net.goui.cosmicdungeon.block.entity.*;
import net.goui.cosmicdungeon.command.SpawnerPresetFileStore;
import net.goui.cosmicdungeon.spawner.editor.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.storage.TagValueInput;

public final class SpawnerOwnerGameTests {
    private SpawnerOwnerGameTests() {}

    private static String marker(CosmicSpawnerBlockEntity block) {
        var p = block.getBlockPos();
        return "cosmic_spawner_" + p.getX() + "_" + p.getY() + "_" + p.getZ();
    }

    private static void load(CosmicSpawnerGameTests.Fixture f, CosmicSpawnerBlockEntity block, CompoundTag data) {
        block.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, f.level.registryAccess(), data));
    }

    private static void rename(CosmicSpawnerGameTests.Fixture f, CosmicSpawnerBlockEntity block, String name) {
        var data = block.saveWithoutMetadata(f.level.registryAccess());
        var d = SpawnerEditorConfig.read(block, data);
        var edit = new SpawnerEditorDraft(d.entityId(), name, d.captain(), d.boss(), d.cap(), d.minDelay(), d.maxDelay(),
                d.silent(), d.noAi(), d.invulnerable(), d.persistent(), d.nameVisible(), d.mobScale());
        load(f, block, SpawnerEditorConfig.patch(data, d, edit));
    }

    public static void independent(GameTestHelper helper) {
        try (var f = new CosmicSpawnerGameTests.Fixture(helper, Long.MAX_VALUE - 3281)) {
            var mobs = new ArrayList<Entity>();
            try {
                var a = (CosmicSpawnerBlockEntity) f.level.getBlockEntity(f.spawner(-2, 1, 2));
                var b = (CosmicSpawnerBlockEntity) f.level.getBlockEntity(f.spawner(2, 1, 2));
                var template = new CompoundTag();
                template.putString("SpawnerEntityId", "minecraft:silverfish");
                var mob = new CompoundTag();
                mob.putString("id", "minecraft:silverfish");
                var spawn = new CompoundTag();
                spawn.put("entity", CosmicSpawnDataRules.tagged(mob, marker(a), null));
                template.put("SpawnData", spawn);
                var file = SpawnerPresetFileStore.encode(template, new JsonObject());
                var original = file.deepCopy();
                var preset = SpawnerPresetFileStore.decode(file);
                load(f, a, preset.applyTo(template));
                load(f, b, a.saveWithoutMetadata(f.level.registryAccess())); // Copy a placed block including origin.
                load(f, b, preset.applyTo(b.saveWithoutMetadata(f.level.registryAccess())));
                for (var owner : java.util.List.of(a, b)) {
                    var selected = owner.saveWithoutMetadata(f.level.registryAccess()).getCompoundOrEmpty("SpawnData");
                    var entity = EntityType.loadEntityRecursive(selected.getCompoundOrEmpty("entity"), f.level,
                            EntitySpawnReason.SPAWNER, e -> { e.setPos(f.origin); return e; });
                    f.check(entity != null && f.level.addFreshEntity(entity), "Admit independent silverfish");
                    mobs.add(entity);
                }
                var legacy = EntityType.SILVERFISH.create(f.level, EntitySpawnReason.SPAWNER);
                legacy.setPos(f.origin);
                legacy.setCustomName(Component.literal("Legacy"));
                legacy.addTag(marker(a));
                legacy.addTag(marker(b));
                f.check(f.level.addFreshEntity(legacy), "Admit ambiguous legacy silverfish");
                mobs.add(legacy);
                rename(f, a, "Tater");
                mobs.forEach(CosmicSpawnerEntities::addedOrRetagged);
                f.check(mobs.get(1).getCustomName() == null, "A rename cannot leak to B");
                rename(f, b, "Tot");
                mobs.forEach(CosmicSpawnerEntities::addedOrRetagged);
                f.check("Tater".equals(mobs.get(0).getName().getString()) && "Tot".equals(mobs.get(1).getName().getString()),
                        "Both live mobs retain their own editor name");
                f.check("Legacy".equals(legacy.getName().getString()) && !CosmicSpawnerEntities.tracked(legacy),
                        "Multiple existing owners cannot compete or take a slot");
                f.check(CosmicSpawnerEntities.count(f.level, marker(a)) == 1 && CosmicSpawnerEntities.count(f.level, marker(b)) == 1,
                        "Each spawner owns one mob");
                var first = mobs.getFirst();
                CosmicSpawnerEntities.removed(first); // Same visibility edge as a chunk leaving tracking.
                f.check(!CosmicSpawnerEntities.tracked(first) && CosmicSpawnerEntities.count(f.level, marker(a)) == 1,
                        "Visibility loss retains the original slot");
                CosmicSpawnerEntities.addedOrRetagged(first);
                f.check(CosmicSpawnerEntities.count(f.level, marker(a)) == 1, "Reloading cannot double-count a UUID");
                ((LivingEntity)first).setHealth(0);
                f.check(CosmicSpawnerEntities.count(f.level, marker(a)) == 0 && CosmicSpawnerEntities.count(f.level, marker(b)) == 1,
                        "Death frees only the actual owner's slot");
                mobs.get(1).discard();
                f.check(CosmicSpawnerEntities.count(f.level, marker(b)) == 0, "Despawn releases the second slot");
                f.check(original.equals(file), "Target edits never overwrite the preset file");
            } finally { mobs.forEach(Entity::discard); }
        }
        helper.succeed();
    }
}
