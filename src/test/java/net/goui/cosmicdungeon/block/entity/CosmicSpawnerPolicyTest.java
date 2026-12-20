package net.goui.cosmicdungeon.block.entity;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.goui.cosmicdungeon.block.ModBlocks;
import net.goui.cosmicdungeon.mixin.BaseSpawnerAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.TagValueInput;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CosmicSpawnerPolicyTest {
    private static RegistryAccess lookup() { return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY); }
    private static CosmicSpawnerBlockEntity spawner() {
        return new CosmicSpawnerBlockEntity(new BlockPos(12, 60, -9),
                ModBlocks.COSMIC_MOB_SPAWNER.get().defaultBlockState());
    }
    private static void load(CosmicSpawnerBlockEntity be, CompoundTag tag) {
        be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, lookup(), tag));
    }
    @Test void fixedOrderIsTopNorthWestSouthEastThenDiagonals() {
        var p = new BlockPos(-17, 70, 33);
        assertEquals(List.of(p.above(),p.north(),p.west(),p.south(),p.east(),
                p.north().east(),p.north().west(),p.south().west(),p.south().east()),
                CosmicSpawnerPlacement.candidates(p));
    }
    @Test void obstructionFallsThroughEveryPositionWithoutExpandingTheSearch() {
        var p = BlockPos.ZERO;
        var choices = CosmicSpawnerPlacement.candidates(p);
        for (int i=0;i<choices.size();i++) {
            int first=i; var calls=new AtomicInteger();
            assertEquals(choices.get(i), CosmicSpawnerPlacement.firstClear(p, candidate -> {
                calls.incrementAndGet(); return choices.indexOf(candidate)>=first;
            }));
            assertEquals(i+1,calls.get());
        }
        var calls=new AtomicInteger();
        assertNull(CosmicSpawnerPlacement.firstClear(p,candidate->{calls.incrementAndGet();return false;}));
        assertEquals(9,calls.get());
        assertEquals(p.above(),CosmicSpawnerPlacement.firstClear(p,candidate->true));
    }
    @Test void fullMobSizeMattersForLowCeilings() {
        var p=BlockPos.ZERO;
        var result=CosmicSpawnerPlacement.firstClear(p,candidate->{
            var box=new net.minecraft.world.phys.AABB(candidate.getX()+0.1,candidate.getY(),
                    candidate.getZ()+0.1,candidate.getX()+0.9,candidate.getY()+2.9,candidate.getZ()+0.9);
            var ceiling=new net.minecraft.world.phys.AABB(0,3,0,1,4,1);
            return !box.intersects(ceiling);
        });
        assertEquals(p.north(),result);
    }
    @Test void nativeDelayInvokerAndOwnerAreAvailableWithoutAWorld() {
        var be=spawner();
        assertInstanceOf(BaseSpawnerAccess.class,be.getSpawner());
        assertSame(be,be.getSpawner().getOwner().left().orElseThrow());
    }
    @Test void blockedStateSynchronizesButIsNotDurableAndRetriesAreBounded() {
        var be=spawner();be.setSpawnBlocked(true);be.deferPlacement(100);
        assertFalse(be.mayRetryPlacement(109));assertTrue(be.mayRetryPlacement(110));
        assertFalse(be.saveWithoutMetadata(lookup()).contains("CosmicSpawnBlocked"));
        var client=spawner();load(client,be.getUpdateTag(lookup()));assertTrue(client.isSpawnBlocked());
        be.setSpawnBlocked(false);load(client,be.getUpdateTag(lookup()));assertFalse(client.isSpawnBlocked());
    }
    @Test void difficultyCountdownKeepsAuthoredKnobsAndSurvivesChunkReload() {
        var be = spawner();
        // Native initial loading seeds optional SpawnData before testing the difficulty countdown.
        load(be, be.saveWithoutMetadata(lookup()));
        be.setSpawnerDelayRange(80, 120); be.setSpawnerDelayTicks(20);
        be.setSpawnerSpawnCount(4); be.setSpawnerMobCap(7);
        for (int i = 0; i < 20; i++) be.tickSpawnDelay(2);
        assertEquals(10, be.getSpawnerDelayTicks());
        var saved = be.saveWithoutMetadata(lookup());
        var restored = spawner(); load(restored, saved);
        for (int i = 0; i < 20; i++) restored.tickSpawnDelay(2);
        assertEquals(0, restored.getSpawnerDelayTicks());
        assertEquals(80, restored.getSpawnerMinSpawnDelay()); assertEquals(120, restored.getSpawnerMaxSpawnDelay());
        assertEquals(4, restored.getSpawnerSpawnCount()); assertEquals(7, restored.getSpawnerMobCap());
        assertEquals(saved.keySet(), restored.saveWithoutMetadata(lookup()).keySet());
    }
    @Test void legacyPlacedSpawnerRetainsConfigurationAndAuthoredGear() {
        var original=spawner();var preset=new CosmicSpawnerPreset();
        preset.setEntityTypeId(ResourceLocation.withDefaultNamespace("skeleton"));
        var sword=new ItemStack(Items.DIAMOND_SWORD);sword.setDamageValue(11);
        sword.set(DataComponents.CUSTOM_NAME,Component.literal("Authored weapon"));
        preset.setEquipment(CosmicSpawnerPreset.Slot.MAINHAND,sword);
        preset.setDropChance(CosmicSpawnerPreset.Slot.MAINHAND,0.35F);
        original.setSpawnerPreset(preset);original.setSpawnerSpawnRange(19);
        original.setSpawnerSpawnCount(7);original.setSpawnerDelayRange(81,119);
        original.setSpawnerDelayTicks(55);original.setSpawnerMobCap(23);original.setBossOneShot(true);
        var saved=original.saveWithoutMetadata(lookup());saved.remove(CosmicSpawnerBlockEntity.DATA_VERSION_KEY);
        var restored=spawner();load(restored,saved);
        assertEquals(19,restored.getSpawnerSpawnRange());assertEquals(7,restored.getSpawnerSpawnCount());
        assertEquals(81,restored.getSpawnerMinSpawnDelay());assertEquals(119,restored.getSpawnerMaxSpawnDelay());
        assertEquals(55,restored.getSpawnerDelayTicks());assertEquals(1,restored.getSpawnerMobCap());
        assertTrue(restored.isBossOneShot());assertFalse(restored.hasBossSpawned());
        assertTrue(ItemStack.matches(sword,restored.getSpawnerPreset().getEquipment(CosmicSpawnerPreset.Slot.MAINHAND)));
        assertEquals(0.35F,restored.getSpawnerPreset().getDropChance(CosmicSpawnerPreset.Slot.MAINHAND));
        var again=spawner();load(again,restored.saveWithoutMetadata(lookup()));
        assertEquals(restored.saveWithoutMetadata(lookup()),again.saveWithoutMetadata(lookup()));
    }
    @Test void absoluteSpawnNbtAndWeightedPotentialsSurviveRoundTrip() {
        var saved=spawner().saveWithoutMetadata(lookup());
        var entity=new CompoundTag();entity.putString("id","minecraft:zombie");
        entity.putString("CustomName","authored");
        var pos=new ListTag();pos.add(DoubleTag.valueOf(987));pos.add(DoubleTag.valueOf(77));pos.add(DoubleTag.valueOf(654));
        entity.put("Pos",pos);
        var spawn=new CompoundTag();spawn.put("entity",entity);
        var weighted=new CompoundTag();weighted.putInt("weight",3);weighted.put("data",spawn.copy());
        var potentials=new ListTag();potentials.add(weighted);
        saved.put("SpawnData",spawn);saved.put("SpawnPotentials",potentials);
        saved.putString("SpawnerEntityId","minecraft:zombie");
        var be=spawner();load(be,saved);var round=be.saveWithoutMetadata(lookup());
        assertEquals(pos,round.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").get("Pos"));
        assertEquals(potentials,round.get("SpawnPotentials"));
    }
    @Test void detectionRequiresAnEligibleVisibleNearbyPlayer() {
        assertTrue(CosmicSpawnerAwareness.detects(64,true,true));
        assertFalse(CosmicSpawnerAwareness.detects(64.01,true,true));
        assertFalse(CosmicSpawnerAwareness.detects(4,false,true));
        assertFalse(CosmicSpawnerAwareness.detects(4,true,false));
    }
    @Test void normalizeOldCapsBeforeFirstSpawnAndOnSave() {
        for (int cap : new int[]{0,1,7,10,11,25,Integer.MAX_VALUE}) {
            var saved = spawner().saveWithoutMetadata(lookup());
            saved.putInt("SpawnerMobCap", cap);
            var restored = spawner();
            load(restored, saved);
            int expected = cap == 0 || cap > 10 ? 10 : cap;
            assertEquals(expected, restored.getSpawnerMobCap());
            assertEquals(expected, restored.saveWithoutMetadata(lookup()).getIntOr("SpawnerMobCap", -1));
        }
    }

    @Test void legacyNearbyNumbersRoundTripIndependentlyOfTenMobLimit() {
        var saved = spawner().saveWithoutMetadata(lookup());
        saved.remove(CosmicSpawnerBlockEntity.DATA_VERSION_KEY);
        saved.putInt("SpawnerMobCap", 0);
        saved.putShort("MaxNearbyEntities", (short) 6);
        saved.putShort("SpawnRange", (short) 9);
        var be = spawner();
        load(be, saved);
        var restored = spawner();
        load(restored, be.saveWithoutMetadata(lookup()));
        assertEquals(6, restored.getSpawnerMaxNearbyEntities());
        assertEquals(9, restored.getSpawnerSpawnRange());
        assertEquals(10, restored.getSpawnerMobCap());
        assertFalse(CosmicSpawnerRuntime.fitsCap(restored.getSpawnerMobCap(), 1000, 4));
        restored.setSpawnerMaxNearbyEntities(0);
        assertTrue(CosmicSpawnerRuntime.fitsCap(restored.getSpawnerMobCap(), 0, 4));
        restored.setSpawnerMobCap(5);
        assertTrue(CosmicSpawnerRuntime.fitsCap(restored.getSpawnerMobCap(), 4, 1));
        assertFalse(CosmicSpawnerRuntime.fitsCap(restored.getSpawnerMobCap(), 5, 1));
    }

    @Test void fourAdjacentSpawnersCountTheirOwnTwelveSpiders() {
        var members = new SpawnerMembership<Object>();
        members.put(UUID.randomUUID(), new Object(), Set.of(), true);
        for (int i = 0; i < 4; i++) {
            var owner = "cosmic_spawner_" + i + "_60_1";
            for (int j = 0; j < 3; j++) {
                assertTrue(CosmicSpawnerRuntime.fitsCap(3, members.alive(owner), 1));
                members.put(UUID.randomUUID(), new Object(), Set.of(owner), true);
            }
            assertFalse(CosmicSpawnerRuntime.fitsCap(3, members.alive(owner), 1));
        }
        assertEquals(12, members.size());
    }

    @Test void bossCapIsLockedUntilDisabledAndDoesNotRestoreTheOldValue() {
        var be = spawner();
        be.setSpawnerMobCap(12);
        be.setBossOneShot(true);
        assertEquals(1, be.getSpawnerMobCap());
        be.setSpawnerMobCap(0);
        assertEquals(1, be.getSpawnerMobCap());
        be.setBossOneShot(false);
        assertEquals(1, be.getSpawnerMobCap());
        be.setSpawnerMobCap(7);
        assertEquals(7, be.getSpawnerMobCap());
    }

    @Test void onlyARegisteredActivePhysicalSlotConsumesAndOnlyTestMembersAreExcluded() {
        var instance = net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots.primary(1);
        var dev = net.minecraft.world.level.Level.OVERWORLD;
        for (var state : net.goui.cosmicdungeon.dungeon.DungeonRunState.values()) {
            assertEquals(state == net.goui.cosmicdungeon.dungeon.DungeonRunState.ACTIVE,
                    SpawnerBossGroups.active(instance, 1, state));
            assertFalse(SpawnerBossGroups.active(dev, 1, state));
            assertFalse(SpawnerBossGroups.active(instance, 2, state));
        }
        var data = new CompoundTag();
        assertFalse(SpawnerBossGroups.excludeFromRun(instance, data));
        data.putString(SpawnerBossGroups.TEST_SOURCE, "template/cosmic_spawner_3_1_2");
        assertTrue(SpawnerBossGroups.excludeFromRun(instance, data));
        assertFalse(SpawnerBossGroups.excludeFromRun(dev, data));
    }

    @Test void restoringTheDimensionRewindsItsOccupancyInBothDirections() {
        String source = "cosmicdungeon:dungeon_1/cosmic_spawner_2_50_7";
        var group = new SpawnerBossGroups();
        var before = SpawnerBossGroups.CODEC.encodeStart(NbtOps.INSTANCE, group).getOrThrow();
        var member = UUID.randomUUID();
        group.add(source, member);
        var occupied = SpawnerBossGroups.CODEC.encodeStart(NbtOps.INSTANCE, group).getOrThrow();
        assertFalse(SpawnerBossGroups.CODEC.parse(NbtOps.INSTANCE, before).getOrThrow().occupied(source));
        group.release(source, member);
        assertTrue(SpawnerBossGroups.CODEC.parse(NbtOps.INSTANCE, occupied).getOrThrow().occupied(source));
    }

    @Test void mountedBossSurvivesReloadUntilTheLastOriginalMemberLeaves() {
        var group = new SpawnerBossGroups();
        String source = "template/cosmic_spawner_0_1_2";
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        group.add(source, a);
        group.add(source, b);
        var encoded = SpawnerBossGroups.CODEC.encodeStart(NbtOps.INSTANCE, group).getOrThrow();
        var loaded = SpawnerBossGroups.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
        assertTrue(loaded.occupied(source));
        loaded.release(source, b);
        loaded.release(source, b);
        assertTrue(loaded.occupied(source));
        loaded.release(source, a);
        assertFalse(loaded.occupied(source));
    }

    @Test void passengerGroupsCannotOverflowTheLivingCap() {
        assertTrue(CosmicSpawnerRuntime.fitsCap(5,3,2));
        assertFalse(CosmicSpawnerRuntime.fitsCap(5,4,2));
        assertFalse(CosmicSpawnerRuntime.fitsCap(5,5,1));
        assertFalse(CosmicSpawnerRuntime.fitsCap(0,500,4));
        assertTrue(CosmicSpawnerRuntime.fitsCap(0,9,1));
        assertFalse(CosmicSpawnerRuntime.fitsCap(0,9,2));
        assertFalse(CosmicSpawnerRuntime.fitsCap(25,10,1));
        assertFalse(CosmicSpawnerRuntime.fitsCap(Integer.MAX_VALUE,Integer.MAX_VALUE,1));
    }
    @Test void freshAwarenessIsIndependentAndSurvivesNativeNbtCopy() {
        var older=new CompoundTag();older.putBoolean(CosmicSpawnerAwareness.AWAKE,true);
        var fresh=new CompoundTag();fresh.putBoolean(CosmicSpawnerAwareness.AWAKE,false);
        assertTrue(CosmicSpawnerAwareness.awake(older,false));
        assertFalse(CosmicSpawnerAwareness.awake(fresh,true)); // distant alert cannot change explicit dormancy
        assertFalse(CosmicSpawnerAwareness.awake(fresh.copy(),true));
        fresh.putBoolean(CosmicSpawnerAwareness.AWAKE,true); // direct damage or local detection
        assertTrue(CosmicSpawnerAwareness.awake(fresh.copy(),false));
        assertTrue(CosmicSpawnerAwareness.awake(new CompoundTag(),true));
        assertFalse(CosmicSpawnerAwareness.awake(new CompoundTag(),false));
    }
    @Test void fightingAndIdleMembersBothCountAgainstTheSameCap() {
        var index=new SpawnerMembership<Object>();var first=new Object();var second=new Object();
        var firstId=UUID.randomUUID();var secondId=UUID.randomUUID();var tag="cosmic_spawner_1_2_3";
        index.put(firstId,first,Set.of(tag),true);index.put(secondId,second,Set.of(tag),true);
        assertEquals(2,index.alive(tag));
        index.alive(firstId,first,false);assertEquals(1,index.alive(tag));
        index.alive(firstId,first,true);assertEquals(2,index.alive(tag));
    }

    @Test void malformedRecordsNeverBecomeDefaultsEvenWhenTheChunkSavesTwice() {
        for (String key : List.of(CosmicSpawnerBlockEntity.DATA_VERSION_KEY, "SpawnerPreset",
                "SpawnData", "SpawnPotentials", "Delay", "SpawnerMobCap", "BossOneShot")) {
            var original = new CompoundTag();
            // saveWithoutMetadata includes the engine-owned empty component map.
            original.put("components", new CompoundTag());
            original.putString("SpawnerEntityId", "minecraft:silverfish");
            original.putString(key, "unexpected shape");
            original.putLongArray("opaque", new long[]{Long.MAX_VALUE, -1});
            var saved = original.copy();
            for (int pass = 0; pass < 2; pass++) {
                var be = spawner();
                load(be, saved);
                assertTrue(be.isReadOnly(), key);
                assertFalse(be.needsDevelopmentUpgrade(), key);
                saved = be.saveWithoutMetadata(lookup());
                assertEquals(original, saved, key);
            }
        }
    }

    @Test void savedMobsRetainOneSlotAcrossReloadAndOnlyFollowMatchingWorldCopies() {
        String world = "cosmicdungeon:dungeon_1";
        String a = "cosmic_spawner_3_20_4", b = "cosmic_spawner_4_20_4";
        var slots = new SpawnerOccupants().scope(world);
        var first = UUID.randomUUID();
        var other = UUID.randomUUID();
        slots.claim(a, first);
        slots.claim(a, first);
        slots.claim(b, other);
        var saved = SpawnerOccupants.CODEC.encodeStart(NbtOps.INSTANCE, slots).getOrThrow();
        var restored = SpawnerOccupants.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().scope(world);
        assertEquals(1, restored.count(a));
        assertEquals(1, restored.count(b));
        restored.claim(a, first);
        assertEquals(1, restored.count(a));
        restored.claim(b, first);
        assertEquals(0, restored.count(a));
        assertEquals(2, restored.count(b));
        restored.release(other);
        restored.release(other);
        assertEquals(1, restored.count(b));
        var copy = SpawnerOccupants.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow()
                .scope("cosmicdungeon:dungeon_instance_04_run_900");
        assertEquals(0, copy.count(a));
        assertEquals(0, copy.count(b));
        String physical = "cosmicdungeon:dungeon_instance_04_run_901";
        var mapping = Map.of(world,physical,world+"_nether",physical+"_nether");
        var admitted = SpawnerOccupants.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().bind(physical,mapping);
        assertEquals(1,admitted.count(a));
        assertEquals(1,admitted.count(b));
        var tag = new CompoundTag();
        tag.putString(CosmicSpawnerEntities.DIMENSION,world);
        var clone = tag.copy();
        admitted.copiedEntity(clone);
        assertEquals(physical,clone.getStringOr(CosmicSpawnerEntities.DIMENSION,""));
        assertEquals(world,tag.getStringOr(CosmicSpawnerEntities.DIMENSION,""));
        var nether = new SpawnerOccupants().bind(physical+"_nether",mapping);
        var traveler = tag.copy();
        nether.copiedEntity(traveler);
        assertEquals(physical,traveler.getStringOr(CosmicSpawnerEntities.DIMENSION,""));
        nether.copiedEntity(traveler);
        assertEquals(physical,traveler.getStringOr(CosmicSpawnerEntities.DIMENSION,""));
        assertEquals(0,nether.count(a));
        admitted.claim(a,first);
        assertEquals(1,admitted.count(a));
        admitted.release(first);
        var again = SpawnerOccupants.CODEC.parse(NbtOps.INSTANCE,
                SpawnerOccupants.CODEC.encodeStart(NbtOps.INSTANCE,admitted).getOrThrow()).getOrThrow().bind(physical,mapping);
        assertEquals(0,again.count(a));
        assertEquals(1,again.count(b));
        assertEquals(1,slots.count(a));
        assertEquals(1, restored.count(b));
    }
}
