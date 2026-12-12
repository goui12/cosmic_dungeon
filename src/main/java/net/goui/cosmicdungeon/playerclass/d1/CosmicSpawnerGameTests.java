package net.goui.cosmicdungeon.playerclass.d1;

import com.mojang.authlib.GameProfile;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import java.util.*;
import java.util.function.Consumer;
import net.goui.cosmicdungeon.block.ModBlocks;
import net.goui.cosmicdungeon.block.entity.CosmicSpawnerBlockEntity;
import net.goui.cosmicdungeon.dungeon.*;
import net.goui.cosmicdungeon.dungeon.d1.D1RunData;
import net.goui.cosmicdungeon.entity.ModEntities;
import net.goui.cosmicdungeon.mercenary.*;
import net.goui.cosmicdungeon.playerclass.api.ClassData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.*;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** Real shared detonation, native loot/removal and event vetoes in isolated synchronous CI fixtures. */
public final class CosmicSpawnerGameTests {
    private CosmicSpawnerGameTests() {}
    static final class Fixture implements AutoCloseable {
        final GameTestHelper helper; final ServerLevel level; final Vec3 origin; final long id;
        final ServerPlayer player; final MercenaryEntity merc;
        final Map<Long,DungeonRunRegistryData.RunRecord> runs; final Map<UUID,ServerPlayer> players;
        final Map<BlockPos,BlockState> blocks = new LinkedHashMap<>();
        final Map<BlockPos,CompoundTag> entities = new HashMap<>();
        final Set<UUID> preexistingItems = new HashSet<>();
        final List<Packet<?>> packets = new ArrayList<>();
        final io.netty.channel.embedded.EmbeddedChannel channel = new io.netty.channel.embedded.EmbeddedChannel();
        @SuppressWarnings("unchecked") Fixture(GameTestHelper helper,long id) {
            this.helper=helper;this.id=id;level=helper.getLevel();var server=level.getServer();
            var anchor=helper.absolutePos(BlockPos.ZERO);
            // Native GameTestInfo awaits the structure's chunks. Adding +1.5 before choosing
            // the chunk can cross its edge, even if the fixture is then centered in that neighbor.
            var chunk=new net.minecraft.world.level.ChunkPos(anchor);
            check(level.areEntitiesActuallyLoadedAndTicking(chunk),
                    "Spawner fixture starts in the native test structure's ticking chunk");
            // All +/-6 block offsets and native drops stay inside that guaranteed-accessible chunk.
            origin=new Vec3(chunk.getMinBlockX()+8.5,anchor.getY()+14.5,chunk.getMinBlockZ()+8.5);
            level.getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(origin,origin).inflate(8))
                    .forEach(item->preexistingItems.add(item.getUUID()));
            var profile=new GameProfile(UUID.randomUUID(),"SpawnerTest");
            player=new ServerPlayer(server,level,profile,ClientInformation.createDefault());
            var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND) {
                @Override public io.netty.channel.Channel channel(){return channel;}
            };
            player.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(server,connection,player,
                    net.minecraft.server.network.CommonListenerCookie.createInitial(profile,false)) {
                @Override public void send(Packet<?> packet){packets.add(packet);}
                @Override public void send(Packet<?> packet,io.netty.channel.ChannelFutureListener listener){packets.add(packet);}
            };
            player.setGameMode(GameType.SURVIVAL);player.setHealth(20);player.setPos(origin);
            var tag=new CompoundTag();tag.putString(ClassData.KEY_CLASS_ID,"pyroclast");
            player.getPersistentData().put(ClassData.ROOT_TAG,tag);
            var contract=new MercenaryContract(UUID.randomUUID(),player.getUUID(),"pyroclast",2,50);
            var run=new DungeonRunRegistryData.RunRecord(id,"dungeon_1","minecraft:overworld",0,
                    List.of(level.dimension().location().toString()),1,"ACTIVE","",0,
                    List.of(player.getUUID()),List.of(),List.of()).withMercenaries(List.of(contract));
            try {
                var rf=DungeonRunRegistryData.class.getDeclaredField("runsById");rf.setAccessible(true);
                runs=(Map<Long,DungeonRunRegistryData.RunRecord>)rf.get(DungeonRunRegistryData.get(server));
                var pf=PlayerList.class.getDeclaredField("playersByUUID");pf.setAccessible(true);
                players=(Map<UUID,ServerPlayer>)pf.get(server.getPlayerList());
            } catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            check(!runs.containsKey(id)&&!players.containsKey(player.getUUID()),"Isolated fixture IDs");
            runs.put(id,run);players.put(player.getUUID(),player);
            merc=new MercenaryEntity(ModEntities.MERCENARY.get(),level);merc.initialize(id,contract);
            merc.setPos(origin);merc.setNoAi(true);
        }
        BlockPos place(int x,int y,int z,BlockState state) {
            var pos=BlockPos.containing(origin).offset(x,y,z);
            if(!blocks.containsKey(pos)){
                blocks.put(pos,level.getBlockState(pos));
                var be=level.getBlockEntity(pos);if(be!=null)entities.put(pos,be.saveWithFullMetadata(level.registryAccess()));
            }
            level.setBlockAndUpdate(pos,state);return pos;
        }
        BlockPos spawner(int x,int y,int z) {
            var pos=place(x,y,z,ModBlocks.COSMIC_MOB_SPAWNER.get().defaultBlockState());
            ((CosmicSpawnerBlockEntity)level.getBlockEntity(pos)).setSpawnerSpawnRange(17);return pos;
        }
        FireworkRocketEntity rocket(LivingEntity owner) {
            return new FireworkRocketEntity(level,new ItemStack(net.goui.cosmicdungeon.item.ModItems.CINDERBITE.get()),
                    owner,origin.x,origin.y,origin.z,true);
        }
        void check(boolean value,String message){helper.assertTrue(value,Component.literal(message));}
        boolean remains(BlockPos pos){return level.getBlockState(pos).is(ModBlocks.COSMIC_MOB_SPAWNER.get());}
        List<ItemEntity> newDrops(){
            return level.getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(origin,origin).inflate(8))
                    .stream().filter(item->!preexistingItems.contains(item.getUUID())).toList();
        }
        @Override public void close(){
            newDrops().forEach(ItemEntity::discard);
            blocks.forEach(level::setBlockAndUpdate);
            entities.forEach((pos,tag)->{var be=level.getBlockEntity(pos);if(be!=null)be.loadWithComponents(
                    net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,level.registryAccess(),tag));});
            players.remove(player.getUUID());runs.remove(id);D1RunData.get(level.getServer()).clearRun(id);
            merc.discard();channel.finishAndReleaseAll();
        }
    }
    public static void player(GameTestHelper helper){destruction(helper,false);}
    public static void mercenary(GameTestHelper helper){destruction(helper,true);}
    private static void futureBoss(Fixture f, CosmicSpawnerBlockEntity block) {
        var data = block.saveWithoutMetadata(f.level.registryAccess());
        data.putBoolean("BossOneShot", true);
        data.putInt("CosmicSpawnerDataVersion", Integer.MAX_VALUE);
        block.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, f.level.registryAccess(), data));
        f.check(block.isReadOnly(), "Future boss format must remain opaque");
    }
    private static void destruction(GameTestHelper helper,boolean hired){
        try(var f=new Fixture(helper,Long.MAX_VALUE-(hired?132:131))){
            var exposed=f.spawner(-2,0,0);var screened=f.spawner(-4,0,0);
            var boundary=f.spawner(0,0,5);var outside=f.spawner(0,0,-6);
            var shielded=f.spawner(3,0,0);var wall=f.place(2,0,0,Blocks.STONE.defaultBlockState());
            var protectedPos=f.spawner(0,3,0);var vetoed=f.spawner(0,-3,0);
            var ordinary=f.place(1,0,0,Blocks.STONE.defaultBlockState());
            var bossPos = f.spawner(0, 0, -3);
            var boss = (CosmicSpawnerBlockEntity) f.level.getBlockEntity(bossPos);
            boss.setBossOneShot(true);
            var bossData = boss.saveWithoutMetadata(f.level.registryAccess());
            var unknown = f.spawner(-1, 1, -2);
            futureBoss(f, (CosmicSpawnerBlockEntity) f.level.getBlockEntity(unknown));
            var retuned = f.spawner(0, 2, 2);
            var authored=((CosmicSpawnerBlockEntity)f.level.getBlockEntity(protectedPos)).saveWithoutMetadata(f.level.registryAccess());
            var regions = net.goui.cosmicdungeon.region.RegionRegistryData.get(f.level);
            String template = net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots.templateDimensionForPhysical(
                    f.level.getServer(), f.level.dimension()).location().toString();
            String key = "test_" + f.id;
            var denied = f.spawner(-2, 1, 3);
            f.check(regions.create(key, template, exposed, exposed), "Create protected test cell");
            f.check(regions.create(key + "_deny", template, denied, denied), "Create explicit spawner veto cell");
            regions.setFlag(key + "_deny", "spawners", "false");
            regions.setFlag(key + "_deny", "break", "true");
            var shot=f.rocket(hired?f.merc:f.player);
            Consumer<BlockEvent.BreakEvent> protection=e->{if(e.getLevel()==f.level&&e.getPos().equals(protectedPos))e.setCanceled(true);
                if(e.getLevel()==f.level&&e.getPos().equals(retuned))
                    ((CosmicSpawnerBlockEntity) f.level.getBlockEntity(retuned)).setBossOneShot(true);};
            Consumer<ExplosionEvent.Detonate> filter=e->{if(e.getExplosion().getDirectSourceEntity()==shot){
                e.getAffectedBlocks().remove(vetoed);e.getAffectedBlocks().add(ordinary);e.getAffectedBlocks().add(exposed);
            }};
            NeoForge.EVENT_BUS.addListener(protection);NeoForge.EVENT_BUS.addListener(filter);
            try {
                for (String flag : List.of("explode", "spread", "burn", "mobgrief")) {
                    f.check(!regions.allows(exposed, f.level, flag) && regions.allows(wall, f.level, flag),
                            "Only affected cells use the environmental default for " + flag);
                }
                var inward = new BlockEvent.FluidPlaceBlockEvent(f.level, exposed, wall, Blocks.FIRE.defaultBlockState());
                var outward = new BlockEvent.FluidPlaceBlockEvent(f.level, wall, exposed, Blocks.FIRE.defaultBlockState());
                NeoForge.EVENT_BUS.post(inward);
                NeoForge.EVENT_BUS.post(outward);
                f.check(inward.isCanceled() && !outward.isCanceled(), "Lava ignition uses the destination region");
                var affected = new java.util.ArrayList<>(List.of(exposed, wall));
                var terrain = new net.minecraft.world.level.ServerExplosion(f.level, null, null, null, shot.position(), 3,
                        false, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
                var targets = new java.util.ArrayList<net.minecraft.world.entity.Entity>(List.of(f.player));
                NeoForge.EVENT_BUS.post(new ExplosionEvent.Detonate(f.level, terrain, targets, affected));
                f.check(!affected.contains(exposed) && affected.contains(wall) && targets.contains(f.player),
                        "Terrain filtering uses the affected cell and leaves entity damage intact");
                f.check(D1RocketAbilities.explode(shot,f.level),"Admitted Pyroclast detonation is handled");
                f.check(!f.remains(exposed)&&!f.remains(boundary),"Exposed spawners through inclusive five-block boundary break");
                f.check(f.remains(unknown), "An opaque future spawner is ineligible for a rocket");
                f.check(f.remains(denied), "Specific spawner deny wins over general break for Pyroclast");
                f.check(f.remains(bossPos) && bossData.equals(boss.saveWithoutMetadata(f.level.registryAccess())),
                        "Boss-mode spawner survives with its authored settings");
                f.check(f.remains(retuned), "Boss mode enabled by a break listener protects the spawner");
                for(var pos:List.of(screened,outside,shielded,protectedPos,vetoed))
                    f.check(f.remains(pos),"Walls, radius and protection vetoes preserve spawners");
                f.check(f.level.getBlockState(wall).is(Blocks.STONE)&&f.level.getBlockState(ordinary).is(Blocks.STONE),
                        "Even event-added ordinary terrain remains intact");
                f.check(authored.equals(((CosmicSpawnerBlockEntity)f.level.getBlockEntity(protectedPos)).saveWithoutMetadata(f.level.registryAccess())),
                        "Protected authored block-entity data remains byte-equivalent");
                int bottles=f.newDrops().stream().filter(i->i.getItem().is(Items.EXPERIENCE_BOTTLE))
                        .mapToInt(i->i.getItem().getCount()).sum();
                f.check(bottles == 0 && f.newDrops().stream().noneMatch(i -> i.getItem().is(ModBlocks.COSMIC_MOB_SPAWNER.get().asItem())),
                        "Two ordinary spawners drop neither bottles nor spawner items");
                var mined = f.spawner(5, 1, 5);
                f.check(f.level.destroyBlock(mined, true, f.player), "Ordinary player-attributed mining breaks the spawner");
                f.check(f.newDrops().stream().noneMatch(i -> i.getItem().is(Items.EXPERIENCE_BOTTLE)
                                || i.getItem().is(ModBlocks.COSMIC_MOB_SPAWNER.get().asItem())),
                        "Ordinary destruction must also leave no bottles or block item");
                f.spawner(-2,0,0);D1RocketAbilities.explode(shot,f.level);
                f.check(f.remains(exposed),"Repeated callback cannot destroy more blocks or duplicate drops");
                var canceled=f.rocket(hired?f.merc:f.player);
                Consumer<ExplosionEvent.Start> start=e->{if(e.getExplosion().getDirectSourceEntity()==canceled)e.setCanceled(true);};
                NeoForge.EVENT_BUS.addListener(start);
                try{D1RocketAbilities.explode(canceled,f.level);f.check(f.remains(exposed),"Explosion start veto is honored");}
                finally{NeoForge.EVENT_BUS.unregister(start);}
                var stale=f.rocket(hired?f.merc:f.player);D1RocketAbilities.capture(stale);f.runs.remove(f.id);
                D1RocketAbilities.explode(stale,f.level);f.check(f.remains(exposed),"Ended run cannot destroy authored spawners");
                helper.succeed();
            }finally{
                regions.delete(key + "_deny");
                regions.delete(key);
                NeoForge.EVENT_BUS.unregister(protection);
                NeoForge.EVENT_BUS.unregister(filter);
            }
        }
    }
    private static net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock
            click(Fixture f, BlockPos pos) {
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP,pos,false);
        var click = new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(
                f.player, net.minecraft.world.InteractionHand.MAIN_HAND, pos, hit);
        net.goui.cosmicdungeon.protection.DungeonProtectionEvents.onRightClickBlock(click);
        return click;
    }

    /** The fixture region covers pos and its north neighbor, leaving the east and upper cells outside. */
    private static void pairedInteractions(Fixture f, BlockPos pos) {
        var left = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, net.minecraft.core.Direction.NORTH)
                .setValue(ChestBlock.TYPE,ChestType.LEFT);
        f.place(4,2,1,Blocks.AIR.defaultBlockState());
        f.place(5,2,1,Blocks.AIR.defaultBlockState());
        f.level.setBlock(pos,left,18);
        f.level.setBlock(pos.east(),left.setValue(ChestBlock.TYPE,ChestType.RIGHT),18);
        f.check(click(f,pos).isCanceled() && click(f,pos.east()).isCanceled(), "Either half respects the container veto");
        f.place(5,2,1,Blocks.AIR.defaultBlockState());
        f.place(4,1,1,Blocks.STONE.defaultBlockState());
        f.place(4,3,1,Blocks.AIR.defaultBlockState());
        var lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER);
        f.level.setBlock(pos,lower,18);
        f.level.setBlock(pos.above(),lower.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),18);
        f.check(click(f,pos).isCanceled() && click(f,pos.above()).isCanceled(), "Either half respects the door veto");
        var locks = net.goui.cosmicdungeon.door.DoorLockData.get(f.level);
        f.check(!locks.isLocked(f.level,pos), "Door lock test starts clean");
        var lock = locks.lock(f.level,pos,f.player.getUUID());
        try {
            var key = new ItemStack(Items.PAPER);
            key.set(net.goui.cosmicdungeon.component.ModDataComponents.DOOR_LOCK_ID.get(),lock.lockId);
            f.player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,key);
            f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Blocks.DIRT));
            var event = click(f,pos.above());
            net.goui.cosmicdungeon.door.DoorLockHandler.onRightClickBlock(event);
            f.check(!event.isCanceled() && event.getUseBlock()==net.minecraft.util.TriState.FALSE
                    && key.getCount()==1 && locks.isLocked(f.level,pos), "Placement-only click cannot unlock or consume an offhand key");
        } finally {
            locks.unlock(f.level,pos);
            f.player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
            f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    private static void testRegionTools(Fixture f) {
        var data = net.goui.cosmicdungeon.region.RegionRegistryData.get(f.level);
        var rank = net.goui.cosmicdungeon.auth.RankStore.get(f.level);
        var id = f.player.getUUID();
        var original = rank.getRank(id);
        String key = "test_permissions_" + id;
        var pos = f.place(4, 2, 1, Blocks.BARREL.defaultBlockState());
        String template = net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots.templateDimensionForPhysical(
                f.level.getServer(), f.level.dimension()).location().toString();
        f.check(data.create(key, template, pos, pos.north()), "Create interaction test cell");
        try {
            rank.setRank(id, net.goui.cosmicdungeon.auth.Rank.DUNGEONEER);
            f.check(!net.goui.cosmicdungeon.region.RegionSelectionStore.setPos1(f.player, f.level.dimension(), pos).ok(),
                    "Dungeoneers cannot start a selection");
            var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.NORTH,pos,false);
            java.util.function.BooleanSupplier permitted = () -> {
                var event = new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(
                        f.player, net.minecraft.world.InteractionHand.MAIN_HAND, pos, hit);
                net.goui.cosmicdungeon.protection.DungeonProtectionEvents.onRightClickBlock(event);
                return !event.isCanceled();
            };
            f.place(4, 2, 0, Blocks.AIR.defaultBlockState());
            data.setFlag(key,"place","false");
            f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Blocks.DIRT));
            var use = new net.minecraft.world.item.context.UseOnContext(f.player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
            var first = new UseItemOnBlockEvent(use,UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK);
            net.goui.cosmicdungeon.protection.DungeonProtectionEvents.onUseItemOnBlock(first);
            f.check(!first.isCanceled() && permitted.getAsBoolean(),"Holding dirt must not block an allowed barrel click");
            var after = new UseItemOnBlockEvent(use,UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK);
            net.goui.cosmicdungeon.protection.DungeonProtectionEvents.onUseItemOnBlock(after);
            f.check(after.isCanceled() && f.player.getMainHandItem().getCount()==1,"Placement is vetoed before item spending");
            f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (var entry : java.util.Map.<String, net.minecraft.world.level.block.Block>of("containers", Blocks.BARREL, "doors", Blocks.OAK_TRAPDOOR, "redstone", Blocks.LEVER).entrySet()) {
                f.place(4, 2, 1, entry.getValue().defaultBlockState());
                f.check(f.level.getBlockState(pos).is(entry.getValue()), "Interaction fixture holds " + entry.getKey());
                data.setFlag(key, "interact", "false");
                f.check(permitted.getAsBoolean(), "Specific allow by default for " + entry.getKey());
                data.setFlag(key, "interact", "true");
                data.setFlag(key, entry.getKey(), "false");
                f.check(!permitted.getAsBoolean(), "Deny overrides general interaction for " + entry.getKey());
                rank.setRank(id, net.goui.cosmicdungeon.auth.Rank.DEVELOPER);
                f.check(permitted.getAsBoolean(), "Developers bypass interaction restrictions");
                rank.setRank(id, net.goui.cosmicdungeon.auth.Rank.DUNGEONEER);
            }
            pairedInteractions(f, pos);
            var target=f.spawner(4,2,1);
            var block=(CosmicSpawnerBlockEntity)f.level.getBlockEntity(target);
            java.util.function.BooleanSupplier breakAllowed = () -> {
                var event = new BlockEvent.BreakEvent(f.level,target,f.level.getBlockState(target),f.player);
                net.goui.cosmicdungeon.protection.DungeonProtectionEvents.onBreakBlock(event);
                return !event.isCanceled();
            };
            f.check(breakAllowed.getAsBoolean(),"Ordinary spawners default to allow");
            block.setBossOneShot(true);
            f.check(!breakAllowed.getAsBoolean(),"Default spawner rule does not allow mining a boss");
            data.setFlag(key,"spawners","true");
            f.check(!breakAllowed.getAsBoolean(),"Explicit ordinary permission cannot expose a boss");
            futureBoss(f, block);
            f.check(!breakAllowed.getAsBoolean(), "Unknown save versions cannot be mistaken for ordinary spawners");
            data.setFlag(key, "explode", "true");
            var blast = new net.minecraft.world.level.ServerExplosion(f.level, null, null, null, Vec3.atCenterOf(target),
                    2, false, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY);
            var blocks = new java.util.ArrayList<>(List.of(target));
            NeoForge.EVENT_BUS.post(new ExplosionEvent.Detonate(f.level, blast, new java.util.ArrayList<>(), blocks));
            f.check(blocks.isEmpty(), "Terrain permission cannot destroy an opaque boss");
            rank.setRank(id,net.goui.cosmicdungeon.auth.Rank.DEVELOPER);
            f.check(breakAllowed.getAsBoolean(),"Developer can edit a boss");
            var run = net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots.primary(1);
            var start = net.goui.cosmicdungeon.region.RegionSelectionStore.setPos1(f.player, run, pos);
            var end = net.goui.cosmicdungeon.region.RegionSelectionStore.setPos2(f.player, run, pos.above());
            f.check(!start.ok() && !end.ok() && start.message().contains("development world")
                    && net.goui.cosmicdungeon.region.RegionSelectionStore.get(f.player).isEmpty(),
                    "Temporary runs reject both wand points with development-world guidance");
        } finally {
            rank.setRank(id, original);
            data.delete(key);
        }
    }

    public static void warning(GameTestHelper helper){
        try(var f=new Fixture(helper,Long.MAX_VALUE-133)){
            f.place(4, 2, 2, Blocks.STONE.defaultBlockState());
            testRegionTools(f);
            var pos=f.spawner(0,1,2);var other=f.spawner(1,1,2);var state=f.level.getBlockState(pos);
            f.packets.clear();f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            state.attack(f.level,pos,f.player);state.attack(f.level,pos,f.player);
            f.check(titles(f)==0,"Single combat taps do not warn");
            breakAction(f,pos,net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK);
            net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.tick(f.player);
            f.player.tickCount+=19;net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.tick(f.player);
            f.check(titles(f)==0,"No warning before 20 sustained breaking ticks");
            breakAction(f,pos,net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK);
            breakAction(f,pos,net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK);
            net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.tick(f.player);
            f.player.tickCount+=19;net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.tick(f.player);
            f.check(titles(f)==0,"Release resets the full one-second window");
            f.player.tickCount++;net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.tick(f.player);
            f.check(titles(f)==1,"Sustained wrong-tool breaking warns at 20 ticks");
            var title=(ClientboundSetTitleTextPacket)f.packets.stream().filter(p->p instanceof ClientboundSetTitleTextPacket).findFirst().orElseThrow();
            f.check(title.text().getString().equals("You need a pickaxe to break that!"),"Exact requested warning");
            f.player.tickCount+=80;net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.tick(f.player);
            f.check(titles(f)==1,"Holding after the title does not spam");
            breakAction(f,other,net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK);
            net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.tick(f.player);
            f.player.tickCount+=19;net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.tick(f.player);
            f.check(titles(f)==1,"Retargeting restarts the window");
            f.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.WOODEN_PICKAXE));
            f.player.tickCount+=20;net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.tick(f.player);
            f.check(titles(f)==1,"Any tagged pickaxe needs no warning");
            f.check(f.remains(pos)&&f.remains(other),"Feedback does not alter either authored spawner");
            helper.succeed();
        }
    }
    private static long titles(Fixture f){return f.packets.stream().filter(p->p instanceof ClientboundSetTitleTextPacket).count();}
    private static void breakAction(Fixture f,BlockPos pos,net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action action){
        f.player.gameMode.handleBlockBreakAction(pos,action,net.minecraft.core.Direction.NORTH,f.level.getMaxY(),0);
    }
}
