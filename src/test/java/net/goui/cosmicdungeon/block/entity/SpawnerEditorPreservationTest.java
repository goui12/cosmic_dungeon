package net.goui.cosmicdungeon.block.entity;

import net.goui.cosmicdungeon.block.ModBlocks;
import net.goui.cosmicdungeon.command.SpawnerPresetFileStore;
import java.util.List;
import net.goui.cosmicdungeon.spawner.editor.*;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset.Slot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpawnerEditorPreservationTest {
    private static RegistryAccess lookup(){return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);}
    private static CosmicSpawnerBlockEntity be(){return new CosmicSpawnerBlockEntity(new BlockPos(12,60,-9),ModBlocks.COSMIC_MOB_SPAWNER.get().defaultBlockState());}
    private static void load(CosmicSpawnerBlockEntity be,CompoundTag tag){
        be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,lookup(),tag));
    }
    private static SpawnerEditorDraft cap(SpawnerEditorDraft d,int cap){
        return new SpawnerEditorDraft(d.entityId(),d.name(),d.captain(),d.boss(),cap,d.minDelay(),d.maxDelay(),
                d.silent(),d.noAi(),d.invulnerable(),d.persistent(),d.nameVisible());
    }
    @Test void unknownRootPresetAndRuleFieldsSurviveRealLoadSave(){
        var b=be();var p=new CosmicSpawnerPreset();p.setEntityTypeId(ResourceLocation.withDefaultNamespace("zombie"));
        p.addConfiguredIntrinsicDropRule(ResourceLocation.withDefaultNamespace("diamond"),0.35F,2,CosmicSpawnerPreset.IntrinsicDropRule.Kind.CUSTOM_ADDITION);
        b.setSpawnerPreset(p);var tag=b.saveWithoutMetadata(lookup());tag.putString("FutureAuthor","untouched");
        var preset=tag.getCompoundOrEmpty("SpawnerPreset");preset.putString("FuturePreset","retained");
        var rules=preset.getCompoundOrEmpty("intrinsicDropRules");
        for(String key:rules.keySet())rules.getCompoundOrEmpty(key).putLong("FutureRule",912L);
        load(b,tag);var round=b.saveWithoutMetadata(lookup());
        assertEquals("untouched",round.getStringOr("FutureAuthor",""));
        assertEquals("retained",round.getCompoundOrEmpty("SpawnerPreset").getStringOr("FuturePreset",""));
        for(String key:rules.keySet())assertEquals(912L,round.getCompoundOrEmpty("SpawnerPreset")
                .getCompoundOrEmpty("intrinsicDropRules").getCompoundOrEmpty(key).getLongOr("FutureRule",0));
    }
    @Test void bossCapLockPreservesStyledNameWeightedDataNativeLimitsAndBossProgress(){
        var b=be();var p=new CosmicSpawnerPreset();p.setEntityTypeId(ResourceLocation.withDefaultNamespace("zombie"));
        p.setCustomName(Component.literal("Authored").withStyle(net.minecraft.ChatFormatting.GOLD));b.setSpawnerPreset(p);
        var tag=b.saveWithoutMetadata(lookup());tag.putBoolean("BossOneShot",true);tag.putBoolean("BossHasSpawned",true);
        tag.putInt("MaxNearbyEntities",11);tag.putInt("SpawnCount",7);tag.putInt("RequiredPlayerRange",19);
        var spawn=new CompoundTag();var entity=new CompoundTag();entity.putString("id","minecraft:zombie");
        entity.putString("CustomMarker","authored");spawn.put("entity",entity);
        var potentials=new ListTag();var choice=new CompoundTag();choice.putInt("weight",4);choice.put("data",spawn);
        potentials.add(choice);tag.put("SpawnData",spawn.copy());tag.put("SpawnPotentials",potentials);
        load(b,tag);tag=b.saveWithoutMetadata(lookup());var before=SpawnerEditorConfig.read(b,tag);
        var patched=SpawnerEditorConfig.patch(tag,before,cap(before,8));load(b,patched);var round=b.saveWithoutMetadata(lookup());
        assertEquals(tag.get("SpawnerPreset"),round.get("SpawnerPreset"));
        assertEquals(tag.get("SpawnPotentials"),round.get("SpawnPotentials"));
        assertEquals(tag.get("SpawnData"),round.get("SpawnData"));
        assertTrue(round.getBooleanOr("BossHasSpawned",false));assertEquals(11,b.getSpawnerMaxNearbyEntities());
        assertEquals(7,b.getSpawnerSpawnCount());assertEquals(19,b.getSpawnerRequiredPlayerRange());assertEquals(1,b.getSpawnerMobCap());
    }
    @Test void editingOnlyScaleLeavesLegacyWeightedAndAuthoredNbtIntactAndRoundTripsThePacket() {
        var be=be();be.setSpawnerEntityId("minecraft:wither_skeleton");
        var source=be.saveWithoutMetadata(lookup());
        source.remove(CosmicSpawnerBlockEntity.DATA_VERSION_KEY);
        source.putString("ExtraAuthorData","retained");
        var mob=new CompoundTag();mob.putString("id","minecraft:wither_skeleton");
        var attributes=new ListTag();var scale=new CompoundTag();scale.putString("id","minecraft:scale");
        scale.putDouble("base",1.25);attributes.add(scale);mob.put("attributes",attributes);
        var spawn=new CompoundTag();spawn.put("entity",mob);source.put("SpawnData",spawn.copy());
        var weighted=new CompoundTag();weighted.putInt("weight",3);weighted.put("data",spawn);
        var choices=new ListTag();choices.add(weighted);source.put("SpawnPotentials",choices);
        load(be,source);
        var saved=be.saveWithoutMetadata(lookup());
        var original=SpawnerEditorConfig.read(be,saved);
        assertEquals(1.0,original.mobScale());assertFalse(saved.contains(SpawnerMobScale.KEY));
        var state=new net.goui.cosmicdungeon.client.screen.spawner.SpawnerEditorState(java.util.UUID.randomUUID(),original);
        state.mobScale("0.5");
        var scaled=SpawnerEditorConfig.patch(saved,original,state.draft());
        var expected=saved.copy();expected.putDouble(SpawnerMobScale.KEY,0.5);assertEquals(expected,scaled);
        load(be,scaled);assertEquals(0.5,be.getSpawnerMobScale());
        var round=be.saveWithoutMetadata(lookup());assertEquals(scaled,round);
        assertEquals(saved,SpawnerEditorConfig.patch(round,state.draft(),original));

        var request=new net.goui.cosmicdungeon.network.SpawnerEditorPayloads.Request(state.session(),
                net.goui.cosmicdungeon.network.SpawnerEditorPayloads.Kind.APPLY,state.draft());
        var raw=io.netty.buffer.Unpooled.buffer();
        try {
            var buf=new net.minecraft.network.RegistryFriendlyByteBuf(raw,RegistryAccess.EMPTY);
            var codec=net.goui.cosmicdungeon.network.SpawnerEditorPayloads.Request.STREAM_CODEC;
            codec.encode(buf,request);assertEquals(state.draft(),codec.decode(buf).draft());assertEquals(0,buf.readableBytes());
        } finally { raw.release(); }
    }
    @Test void noOpPatchIsDetachedAndByteEquivalent(){
        var d=SpawnerEditorDraft.empty();var source=new CompoundTag();source.putString("unknown","keep");
        var result=SpawnerEditorConfig.patch(source,d,d);assertEquals(source,result);assertNotSame(source,result);
    }
    @Test void conflictFingerprintIgnoresOnlyRuntimeDelay(){
        var a=new CompoundTag();a.putInt("Delay",1);a.putInt("MinSpawnDelay",40);
        var b=a.copy();b.putInt("Delay",99);assertEquals(SpawnerEditorConfig.comparable(a),SpawnerEditorConfig.comparable(b));
        b.putInt("MinSpawnDelay",50);assertNotEquals(SpawnerEditorConfig.comparable(a),SpawnerEditorConfig.comparable(b));
    }
    private static String hoverName(CosmicSpawnerBlockEntity source) {
        var safe = SpawnerEditorService.hoverDetails(source, lookup());
        assertFalse(safe.contains("SpawnPotentials"));
        var detail = safe.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity");
        assertTrue(java.util.Set.of("CustomName").containsAll(detail.keySet()));
        var detached = be();
        load(detached, safe);
        assertFalse(detached.isReadOnly());
        return detached.getSpawnerDisplayMobName();
    }
    @Test void nativeFallbackNameAndClearingAgreeAcrossEditorAndHoverAfterReload() {
        var block = be();
        var source = block.saveWithoutMetadata(lookup());
        source.putString("SpawnerEntityId", "minecraft:silverfish");
        var entity = new CompoundTag();
        entity.putString("id", "minecraft:silverfish");
        entity.store("CustomName", net.minecraft.network.chat.ComponentSerialization.CODEC, Component.literal("Tot"));
        var spawn = new CompoundTag();
        spawn.put("entity", entity);
        source.put("SpawnData", spawn);
        load(block, source);
        assertEquals("Tot", block.getSpawnerDisplayMobName());
        assertEquals("Tot", hoverName(block));
        assertEquals("Tot", SpawnerEditorConfig.read(block, source).name());
        var named = SpawnerEditorConfig.rename(source, "Tater");
        load(block, named);
        assertEquals("Tater", block.effectiveMobName().getString());
        assertEquals("Tater", hoverName(block));
        assertEquals("Tater", SpawnerEditorConfig.read(block, named).name());
        var cleared = SpawnerEditorConfig.rename(named, "");
        assertFalse(cleared.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").contains("CustomName"));
        // A weighted alternative carrying a native name cannot override a deliberate clear.
        cleared.put("SpawnData", spawn.copy());
        load(block, cleared);
        assertEquals("unnamed", block.getSpawnerDisplayMobName());
        assertEquals("unnamed", hoverName(block));
        assertEquals("", SpawnerEditorConfig.read(block, cleared).name());
        assertNull(block.effectiveMobName());
    }

    @Test void publicUpdateDoesNotDisclosePrivateConfiguration(){
        var b=be();b.setSpawnerPreset(new CosmicSpawnerPreset());b.setSpawnerMobCap(9);b.setBossOneShot(true);
        var publicTag=b.getUpdateTag(lookup());
        assertEquals(java.util.Set.of("CosmicSpawnerDataVersion","SpawnerEntityId","CosmicSpawnBlocked"),publicTag.keySet());
        assertFalse(publicTag.contains("SpawnerPreset"));assertFalse(publicTag.contains("SpawnPotentials"));
    }
    @Test void futureStorageVersionsAreNeverDowngraded(){
        var b=be();var tag=b.saveWithoutMetadata(lookup());tag.putInt(CosmicSpawnerBlockEntity.DATA_VERSION_KEY,999);
        var p=new CompoundTag();p.putInt("presetVersion",999);p.putString("entityType","minecraft:zombie");tag.put("SpawnerPreset",p);
        load(b,tag);var round=b.saveWithoutMetadata(lookup());
        assertEquals(999,round.getIntOr(CosmicSpawnerBlockEntity.DATA_VERSION_KEY,0));
        assertEquals(999,round.getCompoundOrEmpty("SpawnerPreset").getIntOr("presetVersion",0));
    }
    @Test void editorOnlyPresetDoesNotClaimAuthoredEquipmentSlots(){
        var before=SpawnerEditorDraft.empty();
        var after=new SpawnerEditorDraft(before.entityId(),"name",false,false,0,200,800,true,false,false,false,false);
        var patched=SpawnerEditorConfig.patch(new CompoundTag(),before,after);
        assertEquals(0,patched.getCompoundOrEmpty("SpawnerPreset").getIntOr("equipmentMask",-1));
        assertFalse(patched.getCompoundOrEmpty("SpawnerPreset").getBooleanOr("intrinsicDropsOverride",true));
        var p=CosmicSpawnerPreset.load(TagValueInput.create(ProblemReporter.DISCARDING,lookup(),patched.getCompoundOrEmpty("SpawnerPreset")));
        p.setEquipment(CosmicSpawnerPreset.Slot.MAINHAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
        var out=net.minecraft.world.level.storage.TagValueOutput.createWithContext(ProblemReporter.DISCARDING,lookup());p.save(out);
        assertEquals(1<<CosmicSpawnerPreset.Slot.MAINHAND.ordinal(),out.buildResult().getIntOr("equipmentMask",0));
    }
    @Test void explicitClearWinsOverUnchangedWeightedAuthoredName(){
        var b=be();var tag=b.saveWithoutMetadata(lookup());
        var spawn=new CompoundTag();var entity=new CompoundTag();entity.putString("id","minecraft:zombie");
        entity.store("CustomName",ComponentSerialization.CODEC,Component.literal("Weighted name"));spawn.put("entity",entity);tag.put("SpawnData",spawn);
        tag.putString("SpawnerEntityId","minecraft:zombie");var preset=new CompoundTag();preset.putString("entityType","minecraft:zombie");
        preset.putBoolean("nameOverride",true);tag.put("SpawnerPreset",preset);load(b,tag);
        assertEquals("",SpawnerEditorConfig.read(b,b.saveWithoutMetadata(lookup())).name());
    }
    @Test void failedLootCommandDoesNotClaimAuthoredDrops(){
        var tag=new CompoundTag();tag.putBoolean("intrinsicDropsOverride",false);
        var p=CosmicSpawnerPreset.load(TagValueInput.create(ProblemReporter.DISCARDING,lookup(),tag));
        assertNull(p.addConfiguredIntrinsicDropRule(null,1,1,CosmicSpawnerPreset.IntrinsicDropRule.Kind.CUSTOM_ADDITION));
        assertFalse(p.removeConfiguredIntrinsicDropRule("missing"));assertFalse(p.adjustIntrinsicDropRuleChance("missing",1));
        assertFalse(p.adjustIntrinsicDropRuleCount("missing",1));
        var out=net.minecraft.world.level.storage.TagValueOutput.createWithContext(ProblemReporter.DISCARDING,lookup());p.save(out);
        assertFalse(out.buildResult().getBooleanOr("intrinsicDropsOverride",true));
    }
    @Test void invalidDraftsCannotPatch(){
        var d=SpawnerEditorDraft.empty();assertThrows(IllegalArgumentException.class,()->SpawnerEditorConfig.patch(new CompoundTag(),d,cap(d,-1)));
        assertFalse(new SpawnerEditorDraft("minecraft:zombie","",true,false,0,200,800,false,false,false,false,false).error().isEmpty());
        assertFalse(new SpawnerEditorDraft("minecraft:zombie","",false,false,0,801,800,false,false,false,false,false).error().isEmpty());
    }

    @Test void futurePresetIsOpaqueIncludingKnownFieldsWithNewShapes(){
        var b=be();var tag=b.saveWithoutMetadata(lookup());tag.putString("SpawnerEntityId","minecraft:skeleton");
        var future=new CompoundTag();future.putInt("presetVersion",CosmicSpawnerPreset.PRESET_VERSION+1);
        future.putInt("equipmentMask",511);future.putInt("dropMask",65535);
        var futureIdentity=new CompoundTag();futureIdentity.putLong("futureId",912L);future.put("entityType",futureIdentity);
        future.putString("eq_mainhand","future component reference");future.putLongArray("customName",new long[]{8L,Long.MAX_VALUE});
        future.putByteArray("futureOpaque",new byte[]{-1,0,9});future.putString("intrinsicDropRules","future rule format");
        tag.put("SpawnerPreset",future.copy());load(b,tag);
        assertTrue(b.getSpawnerPreset().isFutureVersion());
        var round=b.saveWithoutMetadata(lookup());
        assertEquals(future,round.getCompoundOrEmpty("SpawnerPreset"),"Future known fields and their exact NBT types must not be normalized");
        assertEquals("minecraft:skeleton",round.getStringOr("SpawnerEntityId",""),"Future identity shape cannot overwrite independently saved identity");
        load(b,round);assertEquals(future,b.saveWithoutMetadata(lookup()).getCompoundOrEmpty("SpawnerPreset"));
        assertThrows(IllegalArgumentException.class,()->net.goui.cosmicdungeon.command.SpawnerPresetFileStore.validateEditorSnapshot(round));
    }
    private static CompoundTag spawnChoice(String marker){
        var entity=new CompoundTag();entity.putString("id","minecraft:zombie");entity.putString("AuthoredVariant",marker);
        var spawn=new CompoundTag();spawn.put("entity",entity);return spawn;
    }
    @Test void weightedRotationIsIgnoredButAuthoredPotentialAndSelectedEditsConflict(){
        var b=be();b.setSpawnerEntityId("minecraft:zombie");var source=b.saveWithoutMetadata(lookup());
        var first=spawnChoice("first");var second=spawnChoice("second");var choices=new ListTag();
        for(var spawn:java.util.List.of(first,second)){
            var row=new CompoundTag();row.putInt("weight",3);row.put("data",spawn.copy());choices.add(row);
        }
        source.put("SpawnPotentials",choices);source.put("SpawnData",first);load(b,source);
        var original=b.saveWithoutMetadata(lookup());var baseline=SpawnerEditorConfig.comparable(original,b);
        var next=original.copy();next.put("SpawnData",second);load(b,next);var rotated=b.saveWithoutMetadata(lookup());
        assertEquals(baseline,SpawnerEditorConfig.comparable(rotated,b),"Native decorated weighted selection is runtime state");
        assertNotEquals(original.get("SpawnData"),rotated.get("SpawnData"));
        assertEquals(original.get("SpawnPotentials"),rotated.get("SpawnPotentials"));
        var weight=rotated.copy();((CompoundTag)((ListTag)weight.get("SpawnPotentials")).get(0)).putInt("weight",4);
        assertNotEquals(baseline,SpawnerEditorConfig.comparable(weight,b),"Authored weights remain a conflict");
        var authored=rotated.copy();authored.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").putString("AuthoredVariant","external edit");
        assertNotEquals(baseline,SpawnerEditorConfig.comparable(authored,b),"A non-potential selected edit cannot be hidden");
        var unknown=rotated.copy();unknown.putLong("FutureRoot",15);
        assertNotEquals(baseline,SpawnerEditorConfig.comparable(unknown,b),"Unknown root authoring is also a conflict");
        assertEquals(original.get("SpawnPotentials"),choices,"Comparison must not mutate authored alternatives");
    }


    @Test void optionalTraitsRoundTripThroughRealBlockAndIndependentFiles() {
        var b = be();
        var preset = new CosmicSpawnerPreset();
        preset.setEntityTypeId(ResourceLocation.withDefaultNamespace("spider"));
        b.setSpawnerPreset(preset);
        var legacy = b.saveWithoutMetadata(lookup());
        var base = SpawnerEditorConfig.read(b, legacy);
        assertEquals(SpawnerTraits.DEFAULT, base.traits());
        assertFalse(SpawnerEditorConfig.patch(legacy, base, base).contains(SpawnerTraits.KEY));
        var traits = new SpawnerTraits(80, 4, 1.5, 2, List.of(
                new SpawnerTraits.Buff("minecraft:resistance", 4, 0),
                new SpawnerTraits.Buff("minecraft:speed", 2, 10)));
        var modified = new SpawnerEditorDraft(base.entityId(), base.name(), base.captain(), base.boss(), base.cap(),
                base.minDelay(), base.maxDelay(), base.silent(), base.noAi(), base.invulnerable(), base.persistent(),
                base.nameVisible(), base.mobScale(), traits);
        var patched = SpawnerEditorConfig.patch(legacy, base, modified);
        var file = SpawnerPresetFileStore.decode(SpawnerPresetFileStore.encode(patched, null));
        var copy = file.applyTo(legacy);
        load(b, copy);
        var round = b.saveWithoutMetadata(lookup());
        load(b, round);
        assertEquals(traits, SpawnerEditorConfig.read(b, b.saveWithoutMetadata(lookup())).traits());
        SpawnerTraits.DEFAULT.write(copy);
        assertEquals(traits, SpawnerTraits.read(file.applyTo(legacy)));
        assertEquals(SpawnerTraits.DEFAULT, SpawnerTraits.read(SpawnerPresetFileStore.decode(
                SpawnerPresetFileStore.encode(legacy, null)).applyTo(round)));
        round.getCompoundOrEmpty(SpawnerTraits.KEY).putInt("version", 2);
        load(b, round);
        assertTrue(b.isReadOnly());
        assertEquals(round.get(SpawnerTraits.KEY), b.saveWithoutMetadata(lookup()).get(SpawnerTraits.KEY));
    }

    @Test void rejectHostileUnknownDuplicateAndNonFiniteInputs() {
        var speed = new SpawnerTraits.Buff("minecraft:speed", 2, 60);
        for (var buffs : List.of(List.of(speed, speed), List.of(new SpawnerTraits.Buff("minecraft:poison", 1, 5)),
                List.of(new SpawnerTraits.Buff("minecraft:unknown", 1, 0)),
                List.of(new SpawnerTraits.Buff("minecraft:speed", 0, 1)),
                List.of(new SpawnerTraits.Buff("minecraft:speed", 1, -1)))) {
            assertFalse(new SpawnerTraits(10, 2, 1, 1, buffs).error().isEmpty());
        }
        assertFalse(new SpawnerTraits(20, -1, Double.NaN, 0, List.of()).error().isEmpty());
        assertFalse(new SpawnerTraits(Double.POSITIVE_INFINITY, 1, 1, 1, List.of()).error().isEmpty());
    }

    @Test void previewUsesSelectedMobPreservesNativeArmorAndNeverLeaksPrivateContents() {
        var b = be();
        b.setSpawnerEntityId("minecraft:zombie");
        var source = b.saveWithoutMetadata(lookup());
        var selected = spawnChoice("secret");
        var entity = selected.getCompoundOrEmpty("entity");
        entity.putString("id", "minecraft:skeleton");
        var gear = new CompoundTag();
        var helmet = new CompoundTag();
        helmet.putString("id", "minecraft:iron_helmet");
        helmet.putInt("count", 1);
        gear.put("head", helmet);
        entity.put("equipment", gear);
        source.put("SpawnData", selected);
        load(b, source);
        var first = CosmicSpawnerPreset.equipmentOverlay();
        first.setEntityTypeId(ResourceLocation.withDefaultNamespace("zombie"));
        first.setEquipment(Slot.MAINHAND, new ItemStack(Items.BOW));
        b.setEquipmentOverride(first);
        var before = b.getUpdateTag(lookup());
        assertEquals("minecraft:skeleton", before.getStringOr("SpawnerEntityId", ""));
        assertFalse(before.toString().contains("secret"));
        assertFalse(before.contains("SpawnerPreset"));
        var shown = before.getCompoundOrEmpty(SpawnerPreview.KEY);
        assertEquals("minecraft:iron_helmet", shown.getCompoundOrEmpty("head").getStringOr("id", ""));
        assertEquals("minecraft:bow", shown.getCompoundOrEmpty("mainhand").getStringOr("id", ""));
        var other = be();
        load(other, b.saveWithoutMetadata(lookup()));
        var copy = other.getSpawnerPreset();
        copy.setEquipment(Slot.HEAD, ItemStack.EMPTY);
        copy.setEquipment(Slot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        other.setEquipmentOverride(copy);
        var updated = other.getUpdateTag(lookup()).getCompoundOrEmpty(SpawnerPreview.KEY);
        assertFalse(updated.contains("head"));
        assertEquals("minecraft:diamond_sword", updated.getCompoundOrEmpty("mainhand").getStringOr("id", ""));
        assertEquals(before, b.getUpdateTag(lookup()));
        assertFalse(b.saveWithoutMetadata(lookup()).contains(SpawnerPreview.KEY));
    }
}
