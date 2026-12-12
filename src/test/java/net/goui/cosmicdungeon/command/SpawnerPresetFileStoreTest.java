package net.goui.cosmicdungeon.command;
import com.google.gson.*;
import java.nio.file.*;
import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class SpawnerPresetFileStoreTest {
    @TempDir Path directory;
    private static CompoundTag config(){
        var t=new CompoundTag();t.putString("SpawnerEntityId","minecraft:zombie");t.putInt("MinSpawnDelay",80);t.putInt("MaxSpawnDelay",140);
        t.putInt("SpawnerMobCap",6);t.putInt("SpawnCount",7);t.putInt("MaxNearbyEntities",11);t.putInt("RequiredPlayerRange",22);return t;
    }
    @Test void completeSnbtKeepsNativeWeightedUnknownAndExactNbtTypes(){
        var t=config();t.putByte("FutureByte",(byte)7);t.putLongArray("FutureLongs",new long[]{1L,Long.MAX_VALUE});t.putIntArray("FutureInts",new int[]{-8,9});
        var entity=new CompoundTag();entity.putString("id","minecraft:zombie");entity.putString("FutureEntity","retain");
        var spawn=new CompoundTag();spawn.put("entity",entity);t.put("SpawnData",spawn);
        var choices=new ListTag();var row=new CompoundTag();row.putInt("weight",4);row.put("data",spawn.copy());choices.add(row);t.put("SpawnPotentials",choices);
        var decoded=SpawnerPresetFileStore.decode(SpawnerPresetFileStore.encode(t,new JsonObject()));
        assertTrue(decoded.complete());assertEquals(t,decoded.configuration());
        var target=config();target.putString("TargetUnknown","keep");target.putInt("SpawnCount",1);
        var applied=decoded.applyTo(target);assertEquals(t.get("SpawnPotentials"),applied.get("SpawnPotentials"));
        assertEquals(t.get("FutureByte"),applied.get("FutureByte"));assertEquals(7,applied.getIntOr("SpawnCount",0));assertEquals("keep",applied.getStringOr("TargetUnknown",""));
    }
    @Test void completePresetsReplaceScaleAndLegacyPartialFilesOnlyChangeItWhenProvided(){
        String key=net.goui.cosmicdungeon.block.entity.SpawnerMobScale.KEY;
        var configured=config();configured.putDouble(key,0.5);
        var full=SpawnerPresetFileStore.encode(configured,new JsonObject());
        assertEquals(0.5,SpawnerPresetFileStore.decode(full).applyTo(config()).getDoubleOr(key,-1));
        var plain=SpawnerPresetFileStore.encode(config(),full);
        assertFalse(plain.has("mobScale"));assertFalse(SpawnerPresetFileStore.decode(plain).applyTo(configured).contains(key));
        for(int version=1;version<=3;version++){
            var old=new JsonObject();old.addProperty("formatVersion",version);old.addProperty("entityTypeId","minecraft:wither_skeleton");
            assertEquals(0.5,SpawnerPresetFileStore.decode(old).applyTo(configured).getDoubleOr(key,-1));
            old.addProperty("mobScale",0.75);assertEquals(0.75,SpawnerPresetFileStore.decode(old).applyTo(configured).getDoubleOr(key,-1));
            old.addProperty("mobScale",12);assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.decode(old));
        }
        configured.putString(key,"invalid");assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validate(configured));
        configured.putDouble(key,Double.NaN);assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validate(configured));
    }
    @Test void importKeepsIdentityAndResetsOnlyRuntimeProgress(){
        var t=config();t.putString("id","wrong:block");t.putInt("x",999);t.putInt("Delay",1);t.putBoolean("BossHasSpawned",true);
        var target=config();target.putInt("x",12);target.putString("id","cosmicdungeon:cosmic_mob_spawner");
        var result=SpawnerPresetFileStore.decode(SpawnerPresetFileStore.encode(t,new JsonObject())).applyTo(target);
        assertEquals(12,result.getIntOr("x",0));assertEquals("cosmicdungeon:cosmic_mob_spawner",result.getStringOr("id",""));
        assertFalse(result.getBooleanOr("BossHasSpawned",true));assertEquals(80,result.getIntOr("Delay",0));
    }
    @Test void oldPartialPresetsRetainNativeSettingsAndUpdateCurrentEntity(){
        var legacy=JsonParser.parseString("""
{"entityTypeId":"minecraft:skeleton","minSpawnDelay":40,"maxSpawnDelay":90,"futureMetadata":{"number":9}}
""").getAsJsonObject();
        var authored=new CompoundTag();authored.putInt("presetVersion",5);authored.putString("entityType","minecraft:zombie");
        authored.putString("customName","Authored guard");authored.putBoolean("nameOverride",true);
        authored.putInt("equipmentMask",1);authored.putInt("dropMask",1);authored.putFloat("drop_mainhand",0.375F);
        var weapon=new CompoundTag();weapon.putString("id","minecraft:iron_sword");weapon.putInt("count",1);
        var components=new CompoundTag();components.putInt("minecraft:damage",17);weapon.put("components",components);authored.put("eq_mainhand",weapon);
        var flags=new CompoundTag();flags.putBoolean("Silent",true);flags.putLong("futureFlag",42L);authored.put("entityFlags",flags);
        var rules=new CompoundTag();var rule=new CompoundTag();rule.putString("id","old");rule.putString("item","minecraft:bone");
        rule.putFloat("chance",0.25F);rule.putInt("count",3);rule.putString("kind","CUSTOM_ADDITION");rules.put("old",rule);authored.put("intrinsicDropRules",rules);
        authored.putLongArray("futurePreset",new long[]{7L,Long.MAX_VALUE});
        for(int version=0;version<=3;version++){
            var input=legacy.deepCopy();if(version>0)input.addProperty("formatVersion",version);
            var loaded=SpawnerPresetFileStore.decode(input);assertFalse(loaded.complete());
            var target=config();target.put("SpawnerPreset",authored.copy());var before=target.copy();var applied=loaded.applyTo(target);
            var expected=authored.copy();expected.putString("entityType","minecraft:skeleton");
            assertEquals(7,applied.getIntOr("SpawnCount",0));assertEquals(expected,applied.getCompoundOrEmpty("SpawnerPreset"),"Legacy format "+version+" preserves authored settings and synchronizes only imported entity identity");
            assertEquals(before,target,"Import must not mutate its target snapshot");
            assertEquals("minecraft:skeleton",applied.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id",""));
            var next=SpawnerPresetFileStore.encode(applied,new JsonObject());assertEquals(9,next.getAsJsonObject("futureMetadata").get("number").getAsInt());
        }
    }
    @Test void completePresetWithoutOptionalConfigurationStillReplacesThoseFields(){
        var complete=SpawnerPresetFileStore.decode(SpawnerPresetFileStore.encode(config(),new JsonObject()));
        var target=config();var authored=new CompoundTag();authored.putString("futurePreset","keep only in partial overlays");
        target.put("SpawnerPreset",authored);target.put("SpawnData",new CompoundTag());target.put("SpawnPotentials",new ListTag());
        var applied=complete.applyTo(target);
        assertFalse(applied.contains("SpawnerPreset"));assertFalse(applied.contains("SpawnData"));assertFalse(applied.contains("SpawnPotentials"));
        assertTrue(target.contains("SpawnerPreset"));
    }
    @Test void futureAndMalformedConfigurationsFailWithoutNormalizing(){
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.decode(JsonParser.parseString("""
{"formatVersion":99}
""").getAsJsonObject()));
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.decode(JsonParser.parseString("""
{"formatVersion":4}
""").getAsJsonObject()));
        var t=config();t.putInt("MinSpawnDelay",0);assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validate(t));
        t.putInt("MinSpawnDelay",80);t.putInt("CosmicSpawnerDataVersion",999);assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validate(t));
    }
    @Test void safeNamesExcludeTraversalAndWindowsDevices(){
        for(String name:new String[]{"../world","a/b","a\\b","hello.json","CON","lpt1","","x".repeat(65)})assertFalse(SpawnerPresetFileStore.validName(name),name);
        assertTrue(SpawnerPresetFileStore.validName("Skeleton_Master-2"));
    }
    @Test void fileWritesAreExplicitAndPreserveExistingUnknownMetadata()throws Exception{
        var path=directory.resolve("Test.json");var first=SpawnerPresetFileStore.encode(config(),new JsonObject());first.addProperty("futureFileNote","keep");Files.writeString(path,first.toString());
        var original=Files.readString(path);assertThrows(FileAlreadyExistsException.class,()->SpawnerPresetFileStore.writeFile(path,config(),false));assertEquals(original,Files.readString(path));
        var changed=config();changed.putInt("SpawnCount",12);SpawnerPresetFileStore.writeFile(path,changed,true);
        var saved=JsonParser.parseString(Files.readString(path)).getAsJsonObject();assertEquals("keep",saved.get("futureFileNote").getAsString());
        assertEquals(12,SpawnerPresetFileStore.decode(saved).configuration().getIntOr("SpawnCount",0));
        try(var files=Files.list(directory)){assertEquals(1,files.count());}
    }
    @Test void rejectedOverwriteKeepsOriginalFile()throws Exception{
        var path=directory.resolve("Future.json");Files.writeString(path,"""
{"formatVersion":999,"unknown":true}
""");var before=Files.readAllBytes(path);
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.writeFile(path,config(),true));assertArrayEquals(before,Files.readAllBytes(path));
    }

    @Test void onlyEditorOpeningAcceptsExactUnconfiguredSentinel(){
        var t=config();t.putString("SpawnerEntityId","none");var before=t.copy();
        assertDoesNotThrow(()->SpawnerPresetFileStore.validateEditorSnapshot(t));
        assertEquals(before,t,"Opening validation must not fabricate an entity or mutate data");
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validate(t));
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.decode(SpawnerPresetFileStore.encode(t,new JsonObject())));
        t.putString("SpawnerEntityId","missing:mob");
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validateEditorSnapshot(t));
        t.putString("SpawnerEntityId","none");t.putInt("MinSpawnDelay",0);
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validateEditorSnapshot(t));
        t.putInt("MinSpawnDelay",80);var future=new CompoundTag();future.putInt("presetVersion",999);t.put("SpawnerPreset",future);
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validateEditorSnapshot(t));
    }


    @Test void rejectedLegacyNumbersCannotOverwriteOriginalFile() throws Exception {
        var path = directory.resolve("Silverfish.json");
        for (String malformed : java.util.List.of(
                "{\"formatVersion\":1.5}", "{\"formatVersion\":4294967297}",
                "{\"formatVersion\":2,\"minSpawnDelay\":20.5}", "{\"bossOneShot\":\"yes\"}")) {
            Files.writeString(path, malformed);
            assertThrows(IllegalArgumentException.class, () -> SpawnerPresetFileStore.writeFile(path, config(), true));
            assertEquals(malformed, Files.readString(path));
        }
    }

    @Test void allSupportedFileShapesSurviveTwoExplicitConversions() {
        for (int version = 1; version <= 4; version++) {
            var json = SpawnerPresetFileStore.encode(config(), new JsonObject());
            json.addProperty("formatVersion", version);
            if (version < 4) json.remove("blockEntitySnbt");
            json.addProperty("authoredBy", "Builder");
            var input = json.deepCopy();
            var first = SpawnerPresetFileStore.decode(json).applyTo(config());
            assertEquals(input, json);
            for (int i = 0; i < 2; i++) {
                var next = SpawnerPresetFileStore.encode(first, new JsonObject());
                assertEquals(4, next.get("formatVersion").getAsInt());
                assertEquals("Builder", next.get("authoredBy").getAsString());
                assertEquals(first, SpawnerPresetFileStore.decode(next).applyTo(config()));
            }
        }
    }

    @Test void signedActivationRangeAndNativeWrapperValidation() {
        var t = config();
        t.putShort("RequiredPlayerRange",(short)-1);
        var data = new CompoundTag();
        var mob = new CompoundTag();
        mob.putString("id","zombie");
        mob.put("equipment",new CompoundTag()); // Arbitrary mob gear is independent of a spawn table.
        data.put("entity",mob);
        t.put("SpawnData",data);
        var before = t.copy();
        SpawnerPresetFileStore.validateEditorSnapshot(t);
        var decoded = SpawnerPresetFileStore.decode(SpawnerPresetFileStore.encode(t,new JsonObject()));
        assertEquals(before,decoded.configuration());
        assertEquals(before,t);
        data.put("equipment",new CompoundTag());
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validate(t));
        data.remove("equipment");
        var rules = new CompoundTag();
        rules.putString("sky_light_limit","bad");
        data.put("custom_spawn_rules",rules);
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validate(t));
        data.remove("custom_spawn_rules");
        var row = new CompoundTag();
        row.put("data",data.copy());
        var rows = new ListTag();
        rows.add(row);
        t.put("SpawnPotentials",rows);
        assertThrows(IllegalArgumentException.class,()->SpawnerPresetFileStore.validate(t));
    }
}
