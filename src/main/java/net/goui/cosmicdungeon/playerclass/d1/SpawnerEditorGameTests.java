package net.goui.cosmicdungeon.playerclass.d1;

import java.util.*;
import net.goui.cosmicdungeon.auth.*;
import net.goui.cosmicdungeon.block.entity.*;
import net.goui.cosmicdungeon.network.SpawnerEditorPayloads.*;
import net.goui.cosmicdungeon.spawner.editor.*;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;

/** Native authority/session/application regressions. No preview or test mobs are added to the world. */
public final class SpawnerEditorGameTests {
    private SpawnerEditorGameTests(){}
    private static void encounterChecks(CosmicSpawnerGameTests.Fixture f, SpawnerTraits traits) {
        var tag = new CompoundTag();
        tag.putString("untouched", "keep");
        f.check(SpawnerTraits.read(tag).encounter().trace() == -1, "Legacy default inherits the normal reward");
        traits.write(tag);
        f.check(tag.getCompoundOrEmpty(SpawnerTraits.KEY).getIntOr("version",0) == 1 && SpawnerTraits.read(tag).equals(traits),
                "Positive-only saved traits retain the v1 shape");
        var slow = new EncounterSettings.Debuff("minecraft:slowness", 1, 4, 12, false, 8);
        var rule = new EncounterSettings.Rule(EncounterSettings.Condition.HEALTH, EncounterSettings.Operator.LT,
                5, "minecraft:strength", EncounterSettings.Mode.EDGE, 12);
        var options = new EncounterSettings(25, "minecraft:flame", List.of(slow), List.of(rule));
        var extended = traits.withEncounter(options);
        extended.write(tag);
        f.check(SpawnerTraits.read(tag).equals(extended) && tag.getStringOr("untouched","").equals("keep"),
                "v2 block and preset payload retain effects, Trace, particle and unknown outer fields");
        var malformed = tag.copy();
        malformed.getCompoundOrEmpty(SpawnerTraits.KEY).getCompoundOrEmpty("encounter").putDouble("trace", 1.5);
        boolean rejected = false;
        try { SpawnerTraits.read(malformed); } catch (IllegalArgumentException bad) { rejected = true; }
        f.check(rejected, "Malformed rewards cannot round or silently fall back");
        var mob = new WitherSkeleton(EntityType.WITHER_SKELETON, f.level);
        var data = mob.getPersistentData();
        data.putString(net.goui.cosmicdungeon.economy.D1MobRewardRules.CATEGORY, "prior");
        extended.applyFresh(f.level, mob);
        f.check(!mob.hasEffect(MobEffects.STRENGTH) && mob.hasEffect(MobEffects.RESISTANCE)
                && mob.getData(EncounterRuntime.PARTICLE.get()).equals("minecraft:flame"),
                "Only unconditional effects start immediately");
        f.check(data.getLongOr(net.goui.cosmicdungeon.economy.D1MobRewardRules.TRACE,-1)==25
                && !data.contains(net.goui.cosmicdungeon.economy.D1MobRewardRules.CATEGORY), "One explicit Trace source");
        mob.setHealth(4);
        EncounterRuntime.tick(new net.neoforged.neoforge.event.tick.EntityTickEvent.Post(mob));
        f.check(!mob.hasEffect(MobEffects.STRENGTH), "Strictly less excludes exactly 5 percent");
        mob.setHealth(2);
        EncounterRuntime.tick(new net.neoforged.neoforge.event.tick.EntityTickEvent.Post(mob));
        f.check(mob.hasEffect(MobEffects.STRENGTH), "Crossing below 5 percent enables the configured buff");
        mob.removeEffect(MobEffects.STRENGTH);
        mob.setHealth(20);
        EncounterRuntime.tick(new net.neoforged.neoforge.event.tick.EntityTickEvent.Post(mob));
        mob.setHealth(2);
        EncounterRuntime.tick(new net.neoforged.neoforge.event.tick.EntityTickEvent.Post(mob));
        f.check(!mob.hasEffect(MobEffects.STRENGTH), "Cooling effect cannot recast on another crossing");
        var other = new WitherSkeleton(EntityType.WITHER_SKELETON, f.level);
        traits.withEncounter(options.withTrace(0)).applyFresh(f.level, other);
        f.check(other.getPersistentData().getLongOr(net.goui.cosmicdungeon.economy.D1MobRewardRules.TRACE,-1)==0
                && data.getLongOr(net.goui.cosmicdungeon.economy.D1MobRewardRules.TRACE,-1)==25, "Zero applies only to future roots");
    }

    private static void developer(CosmicSpawnerGameTests.Fixture f){
        RankStore.get(f.level).setRank(f.player.getUUID(),Rank.DEVELOPER);
    }
    private static void look(CosmicSpawnerGameTests.Fixture f,BlockPos pos){
        f.player.lookAt(EntityAnchorArgument.Anchor.EYES,Vec3.atCenterOf(pos));
    }
    private static View view(CosmicSpawnerGameTests.Fixture f){
        return f.packets.stream().filter(p->p instanceof ClientboundCustomPayloadPacket)
                .map(p->((ClientboundCustomPayloadPacket)p).payload()).filter(p->p instanceof View)
                .map(p->(View)p).reduce((a,b)->b).orElseThrow();
    }
    private static SpawnerEditorDraft cap(SpawnerEditorDraft d,int cap){
        return new SpawnerEditorDraft(d.entityId(),d.name(),d.captain(),d.boss(),cap,d.minDelay(),d.maxDelay(),
                d.silent(),d.noAi(),d.invulnerable(),d.persistent(),d.nameVisible());
    }
    private static CosmicSpawnerBlockEntity setup(CosmicSpawnerGameTests.Fixture f){
        developer(f);var pos=f.spawner(0,1,3);
        var be=(CosmicSpawnerBlockEntity)f.level.getBlockEntity(pos);be.setSpawnerEntityId("minecraft:zombie");look(f,pos);return be;
    }
    private static void clear(CosmicSpawnerGameTests.Fixture f){
        RankStore.get(f.level).clearRank(f.player.getUUID());
        SpawnerEditorService.logout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(f.player));
    }
    public static void sessions(GameTestHelper helper){
        try(var f=new CosmicSpawnerGameTests.Fixture(helper,Long.MAX_VALUE-141);
            var second=new CosmicSpawnerGameTests.Fixture(helper,Long.MAX_VALUE-142)){
            try{
                var be=setup(f);var before=be.saveWithoutMetadata(f.level.registryAccess());
                f.check(SpawnerEditorService.open(f.player)==1,"Developer opens looked-at spawner");
                var first=view(f);SpawnerEditorService.request(f.player,new Request(first.session(),Kind.CANCEL,cap(first.draft(),-1)));
                f.check(before.equals(be.saveWithoutMetadata(f.level.registryAccess())),"Cancel with invalid local text never mutates data");
                f.check(view(f).message().isEmpty(), "Quiet close does not announce discarded changes");
                SpawnerEditorService.open(f.player);
                var dirty = view(f);
                SpawnerEditorService.request(f.player,new Request(dirty.session(),Kind.DISCARD,cap(dirty.draft(),4)));
                f.check(view(f).message().equals("Changes discarded."), "A confirmed discard still gives feedback");
                SpawnerEditorService.open(f.player);first=view(f);
                SpawnerEditorService.request(f.player,new Request(UUID.randomUUID(),Kind.APPLY,cap(first.draft(),9)));
                f.check(before.equals(be.saveWithoutMetadata(f.level.registryAccess())),"Forged session cannot mutate target");
                developer(second);second.player.setPos(f.player.position());look(second,be.getBlockPos());
                f.check(SpawnerEditorService.open(second.player)==1,"Concurrent editor opens same target");
                var other=view(second);
                SpawnerEditorService.request(f.player,new Request(first.session(),Kind.APPLY,cap(first.draft(),9)));
                f.check(view(f).status()==Status.APPLIED&&be.getSpawnerMobCap()==9,"Valid draft applies once");
                SpawnerEditorService.request(second.player,new Request(other.session(),Kind.APPLY,cap(other.draft(),12)));
                f.check(view(second).status()==Status.CLOSED&&be.getSpawnerMobCap()==9,"Concurrent stale editor cannot overwrite first change");
                SpawnerEditorService.request(f.player,new Request(first.session(),Kind.APPLY,cap(first.draft(),15)));
                f.check(be.getSpawnerMobCap()==9,"Replayed Apply cannot mutate completed session");
                var freshPos=f.spawner(1,1,3);var fresh=(CosmicSpawnerBlockEntity)f.level.getBlockEntity(freshPos);look(f,freshPos);
                f.check(fresh.getSpawnerEntityId().equals("none"),"New block starts unconfigured");
                var freshBefore=fresh.saveWithoutMetadata(f.level.registryAccess());
                f.check(SpawnerEditorService.open(f.player)==1,"Developer can open a newly placed unconfigured spawner");
                var blank=view(f);
                SpawnerEditorService.request(f.player,new Request(blank.session(),Kind.APPLY,blank.draft()));
                f.check(view(f).status()==Status.INVALID&&freshBefore.equals(fresh.saveWithoutMetadata(f.level.registryAccess())),
                        "Unconfigured Apply remains invalid and cannot silently choose a mob");
                var d=blank.draft();var configured=new SpawnerEditorDraft("minecraft:zombie",d.name(),false,d.boss(),d.cap(),
                        d.minDelay(),d.maxDelay(),d.silent(),d.noAi(),d.invulnerable(),d.persistent(),d.nameVisible());
                SpawnerEditorService.request(f.player,new Request(blank.session(),Kind.APPLY,configured));
                f.check(view(f).status()==Status.APPLIED&&fresh.getSpawnerEntityId().equals("minecraft:zombie"),
                        "Choosing a valid mob applies to the original fresh block");

                var weighted=fresh.saveWithoutMetadata(f.level.registryAccess());var choices=new ListTag();
                var a=spawn("first");var b=spawn("second");
                for(var choice:List.of(a,b)){var row=new CompoundTag();row.putInt("weight",2);row.put("data",choice.copy());choices.add(row);}
                weighted.put("SpawnPotentials",choices);weighted.put("SpawnData",a);
                fresh.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,f.level.registryAccess(),weighted));
                SpawnerEditorService.open(f.player);var weightedView=view(f);
                select(fresh,b);var rotated=fresh.saveWithoutMetadata(f.level.registryAccess());
                SpawnerEditorService.request(f.player,new Request(weightedView.session(),Kind.APPLY,cap(weightedView.draft(),4)));
                f.check(view(f).status()==Status.APPLIED&&fresh.getSpawnerMobCap()==4,"Native weighted selection rotation does not invalidate Apply");
                var applied=fresh.saveWithoutMetadata(f.level.registryAccess());
                f.check(rotated.get("SpawnData").equals(applied.get("SpawnData"))&&rotated.get("SpawnPotentials").equals(applied.get("SpawnPotentials")),
                        "Unrelated edit preserves current weighted selection and all authored alternatives");
                SpawnerEditorService.open(f.player);weightedView=view(f);select(fresh,spawn("external authored change"));
                SpawnerEditorService.request(f.player,new Request(weightedView.session(),Kind.APPLY,cap(weightedView.draft(),5)));
                f.check(view(f).status()==Status.CLOSED&&fresh.getSpawnerMobCap()==4,"Actual selected-data edit outside alternatives still rejects stale Apply");
                helper.succeed();
            }finally{clear(f);clear(second);}
        }
    }
    private static CompoundTag spawn(String marker){
        var entity=new CompoundTag();entity.putString("id","minecraft:zombie");entity.putString("AuthoredVariant",marker);
        var spawn=new CompoundTag();spawn.put("entity",entity);return spawn;
    }
    /** Invoke the same native setter that BaseSpawner.delay uses after choosing an authored potential. */
    private static void select(CosmicSpawnerBlockEntity be,CompoundTag choice){
        try{
            var method=net.minecraft.world.level.BaseSpawner.class.getDeclaredMethod("setNextSpawnData",
                    net.minecraft.world.level.Level.class,BlockPos.class,net.minecraft.world.level.SpawnData.class);
            method.setAccessible(true);var data=net.minecraft.world.level.SpawnData.CODEC.parse(NbtOps.INSTANCE,choice).getOrThrow();
            method.invoke(be.getSpawner(),be.getLevel(),be.getBlockPos(),data);
        }catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
    }
    public static void access(GameTestHelper helper){
        try(var f=new CosmicSpawnerGameTests.Fixture(helper,Long.MAX_VALUE-143)){
            try{
                var be=setup(f);var before=be.saveWithoutMetadata(f.level.registryAccess());
                SpawnerEditorService.open(f.player);var session=view(f);
                RankStore.get(f.level).setRank(f.player.getUUID(),Rank.DUNGEONEER);f.packets.clear();
                SpawnerEditorService.hover(f.player,be.getBlockPos());
                f.check(f.packets.isEmpty(),"Dungeoneer forged hover request yields no detail packet");
                SpawnerEditorService.request(f.player,new Request(session.session(),Kind.APPLY,cap(session.draft(),9)));
                f.check(view(f).status()==Status.CLOSED&&before.equals(be.saveWithoutMetadata(f.level.registryAccess())),"Fresh rank loss rejects Apply");
                f.check(SpawnerEditorService.open(f.player)==0,"Dungeoneer cannot open editor");
                developer(f);SpawnerEditorService.open(f.player);session=view(f);
                f.player.setPos(f.player.position().add(12,0,0));
                SpawnerEditorService.request(f.player,new Request(session.session(),Kind.APPLY,cap(session.draft(),9)));
                f.check(before.equals(be.saveWithoutMetadata(f.level.registryAccess())),"Out-of-range Apply cannot mutate");
                f.player.setPos(f.origin);look(f,be.getBlockPos());SpawnerEditorService.open(f.player);session=view(f);
                f.level.removeBlock(be.getBlockPos(),false);f.spawner(0,1,3);
                var replaced=(CosmicSpawnerBlockEntity)f.level.getBlockEntity(be.getBlockPos());
                SpawnerEditorService.request(f.player,new Request(session.session(),Kind.APPLY,cap(session.draft(),9)));
                f.check(view(f).status()==Status.CLOSED&&replaced.getSpawnerMobCap()==10,"Replacement identity invalidates the session");
                SpawnerEditorService.hover(f.player,replaced.getBlockPos());
                f.check(f.packets.stream().anyMatch(p->p instanceof ClientboundCustomPayloadPacket c&&c.payload() instanceof HoverView),
                        "Actual Developer hover needs no toggle");
                f.check(!replaced.getUpdateTag(f.level.registryAccess()).contains("SpawnerPreset"),"Public chunk update contains no detailed preset");
                helper.succeed();
            }finally{clear(f);}
        }
    }
    public static void flags(GameTestHelper helper){
        try(var f=new CosmicSpawnerGameTests.Fixture(helper,Long.MAX_VALUE-144)){
            var zombie=new Zombie(EntityType.ZOMBIE,f.level);
            var sword=new ItemStack(Items.DIAMOND_SWORD);sword.setDamageValue(17);zombie.setItemSlot(EquipmentSlot.MAINHAND,sword.copy());
            zombie.setCustomName(Component.literal("Weighted authored name"));
            zombie.getPersistentData().putString("cosmicdungeon:spawner_intrinsic_drops","obsolete-marker");
            zombie.getPersistentData().putString("custom:author_note","authored-marker");
            var before=SpawnerEditorDraft.empty();
            var after=new SpawnerEditorDraft("minecraft:zombie","",false,false,0,200,800,true,true,true,true,true);
            var tag=SpawnerEditorConfig.patch(new CompoundTag(),before,after).getCompoundOrEmpty("SpawnerPreset");
            // Explicitly clear an existing name, as the UI does when its baseline name was nonempty.
            var named=new SpawnerEditorDraft("minecraft:zombie","Weighted authored name",false,false,0,200,800,false,false,false,false,false);
            tag=SpawnerEditorConfig.patch(new CompoundTag(),named,after).getCompoundOrEmpty("SpawnerPreset");
            var preset=CosmicSpawnerPreset.load(TagValueInput.create(ProblemReporter.DISCARDING,f.level.registryAccess(),tag));
            preset.applyToEntity(zombie);
            f.check(zombie.isSilent()&&zombie.isNoAi()&&zombie.isInvulnerable()&&zombie.isPersistenceRequired()&&zombie.isCustomNameVisible(),
                    "All five generic flags affect the actual native mob");
            f.check(zombie.getCustomName()==null,"Explicit clear overrides weighted and maintained mob names");
            f.check(ItemStack.matches(sword,zombie.getMainHandItem()),"Metadata-only preset leaves authored native equipment untouched");
            f.check(net.goui.cosmicdungeon.block.entity.CosmicSpawnerEntityIntrinsicDropData.readRules(zombie)
                            .filter(java.util.Map::isEmpty).isPresent(),
                    "A spawner with no authored rows installs an explicit empty loot table");
            f.check(zombie.getPersistentData().getStringOr("custom:author_note","").equals("authored-marker"),
                    "Applying the empty spawner loot table preserves unrelated authored data");
            var captain=new SpawnerEditorDraft("minecraft:pillager","",true,false,0,200,800,false,false,false,false,false);
            var captainTag=SpawnerEditorConfig.patch(new CompoundTag(),before,captain).getCompoundOrEmpty("SpawnerPreset");
            var pillager=new Pillager(EntityType.PILLAGER,f.level);
            CosmicSpawnerPreset.load(TagValueInput.create(ProblemReporter.DISCARDING,f.level.registryAccess(),captainTag)).applyToEntity(pillager);
            f.check(pillager.isPatrolLeader()&&!pillager.isPersistenceRequired(),"Captain does not override an unchecked Persistent flag");
            var future=new CompoundTag();future.putInt("presetVersion",CosmicSpawnerPreset.PRESET_VERSION+1);
            future.putInt("equipmentMask",511);future.putBoolean("intrinsicDropsOverride",true);
            future.putBoolean("nameOverride",true);future.putBoolean("illagerCaptainVariant",true);
            var futurePreset=CosmicSpawnerPreset.load(TagValueInput.create(ProblemReporter.DISCARDING,f.level.registryAccess(),future));
            var existingSword=zombie.getMainHandItem().copy();var existingName=zombie.getCustomName();
            futurePreset.applyToEntity(zombie);
            f.check(ItemStack.matches(existingSword,zombie.getMainHandItem())&&Objects.equals(existingName,zombie.getCustomName())
                    &&zombie.isSilent()&&zombie.isNoAi(),"Unknown future preset does not interpret masks or erase native mob state");
            var skeleton = new WitherSkeleton(EntityType.WITHER_SKELETON, f.level);
            var size = skeleton.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
            size.setBaseValue(1.25);skeleton.refreshDimensions();
            double height = skeleton.getBoundingBox().getYsize();
            SpawnerMobScale.apply(skeleton,1);
            f.check(size.getModifiers().isEmpty() && size.getBaseValue()==1.25, "Default preserves authored scale");
            SpawnerMobScale.apply(skeleton,0.5);SpawnerMobScale.apply(skeleton,0.5);
            f.check(Math.abs(skeleton.getBoundingBox().getYsize()-height/2)<0.0001
                    && size.getBaseValue()==1.25 && size.getModifiers().size()==1,
                    "Wither skeleton scales its physical box immediately and its authored base stays intact");
            var traits = new SpawnerTraits(80, 8, 2, 1.5, List.of(
                    new SpawnerTraits.Buff("minecraft:resistance", 4, 0),
                    new SpawnerTraits.Buff("minecraft:strength", 2, 15)));
            encounterChecks(f, traits);
            double movement = skeleton.getAttributeValue(Attributes.MOVEMENT_SPEED);
            traits.applyFresh(f.level, skeleton);
            f.check(skeleton.getHealth() == 80 && skeleton.getAttributeBaseValue(Attributes.ARMOR) == 8,
                    "Spawner overrides base HP and armor before difficulty scaling");
            f.check(skeleton.getEffect(MobEffects.RESISTANCE).getAmplifier() == 3
                    && skeleton.getEffect(MobEffects.RESISTANCE).getDuration() == net.minecraft.world.effect.MobEffectInstance.INFINITE_DURATION
                    && skeleton.getEffect(MobEffects.STRENGTH).getDuration() == 300, "Resistance IV and timed strength");
            skeleton.setHealth(37);
            skeleton.removeEffect(MobEffects.STRENGTH);
            preset.applyToEntity(skeleton);
            var saved=net.minecraft.world.level.storage.TagValueOutput.createWithContext(ProblemReporter.DISCARDING,f.level.registryAccess());
            skeleton.saveWithoutId(saved);
            var reloaded=new WitherSkeleton(EntityType.WITHER_SKELETON,f.level);
            reloaded.load(TagValueInput.create(ProblemReporter.DISCARDING,f.level.registryAccess(),saved.buildResult()));
            f.check(Math.abs(reloaded.getScale()-0.625)<0.0001, "Native entity save retains spawner scale");
            f.check(reloaded.getHealth() == 37 && reloaded.getMaxHealth() == 80
                    && Math.abs(reloaded.getAttributeValue(Attributes.MOVEMENT_SPEED) - movement * 1.5) < 0.00001
                    && reloaded.getEffect(MobEffects.RESISTANCE).getDuration() == net.minecraft.world.effect.MobEffectInstance.INFINITE_DURATION && !reloaded.hasEffect(MobEffects.STRENGTH),
                    "Reload keeps one multiplier, current health and expired effects");
            var wolf = EntityType.WOLF.create(f.level, EntitySpawnReason.SPAWNER);
            traits.applyFresh(f.level, wolf);
            wolf.setHealth(31);
            wolf.removeEffect(MobEffects.STRENGTH);
            var wolfData = net.minecraft.world.level.storage.TagValueOutput.createWithContext(ProblemReporter.DISCARDING,f.level.registryAccess());
            wolf.saveWithoutId(wolfData);
            var loadedWolf = EntityType.WOLF.create(f.level, EntitySpawnReason.LOAD);
            loadedWolf.load(TagValueInput.create(ProblemReporter.DISCARDING, f.level.registryAccess(), wolfData.buildResult()));
            f.check(!loadedWolf.isTame() && loadedWolf.getMaxHealth() == 80 && loadedWolf.getHealth() == 31
                    && !loadedWolf.hasEffect(MobEffects.STRENGTH), "Wild wolf reload keeps configured maximum without healing");
            wolf.discard();
            loadedWolf.discard();
            skeleton.discard();reloaded.discard();zombie.discard();pillager.discard();helper.succeed();
        }
    }
}
