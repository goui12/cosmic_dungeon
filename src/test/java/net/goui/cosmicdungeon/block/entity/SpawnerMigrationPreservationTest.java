package net.goui.cosmicdungeon.block.entity;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
final class SpawnerMigrationPreservationTest {
    private static RegistryAccess lookup(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
    private static CosmicSpawnerPreset load(CompoundTag tag){
        return CosmicSpawnerPreset.load(TagValueInput.create(ProblemReporter.DISCARDING,lookup(),tag));
    }
    private static CompoundTag save(CosmicSpawnerPreset preset){
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,lookup());preset.save(out);return out.buildResult();
    }
    @Test void mapDropAndEquippedCopyRemainIndependentBeforeAndAfterPhysicalUpgrade() {
        var old = new CompoundTag();
        old.putInt("presetVersion",2);
        var legacy = new CompoundTag();
        legacy.putFloat("minecraft:diamond_sword",0.25f);
        legacy.putFloat("minecraft:bone",0.1f); // A mirror of an existing structured rule.
        old.put("intrinsicDrops",legacy);
        var bone = new CompoundTag();
        bone.putString("id","authored"); bone.putString("item","minecraft:bone");
        bone.putFloat("chance",0.1f); bone.putInt("count",3); bone.putString("kind","CUSTOM_ADDITION");
        var explicit = new CompoundTag(); explicit.put("authored",bone); old.put("intrinsicDropRules",explicit);
        var sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
        sword.setDamageValue(12);
        old.put("eq_mainhand",SpawnerLootStack.encode(sword,lookup())); old.putFloat("drop_mainhand",1);

        var before = load(old);
        var rows = before.getConfiguredIntrinsicDropRules();
        assertEquals(3,rows.size());
        assertEquals(3,rows.get("authored").count());
        assertEquals(1,rows.values().stream().filter(rule -> rule.chance()==0.25f && rule.template().isEmpty()).count());
        assertEquals(1,rows.values().stream().filter(rule -> rule.chance()==1 && !rule.template().isEmpty()).count());
        assertEquals(old,save(before));
        before.upgradeDevelopmentData();
        var upgraded = save(before);
        assertEquals(rows,load(upgraded).getConfiguredIntrinsicDropRules());
        assertEquals(upgraded,CosmicSpawnerPreset.migrateGear(upgraded,new CompoundTag()));
        assertEquals(upgraded,save(load(upgraded)));
    }

    @Test void oldPresetStaysExactUntilDevelopmentUpgradeAndRemainsLosslessAcrossReloads(){
        var old=new CompoundTag();old.putInt("presetVersion",2);old.putString("entityType","minecraft:zombie");
        var opaque=new CompoundTag();opaque.putString("id","futuremod:authored_weapon");opaque.putInt("count",1);
        var components=new CompoundTag();components.putString("futuremod:component","untouched");opaque.put("components",components);
        old.put("eq_mainhand",opaque);old.putLong("future_preset_field",8123);
        var preset=load(old);assertEquals(old,save(preset));
        preset.upgradeDevelopmentData();var expected=old.copy();expected.putInt("presetVersion",net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset.PRESET_VERSION);
        assertEquals(expected,save(preset));assertEquals(expected,save(load(save(preset))));
        var reloaded=load(save(preset));reloaded.setCustomName(net.minecraft.network.chat.Component.literal("Changed"));
        var edited=save(reloaded);
        assertEquals(opaque,edited.get("eq_mainhand"));assertEquals(8123,edited.getLongOr("future_preset_field",0));
        assertEquals(edited,save(load(edited)));
    }
}
