package net.goui.cosmicminimap.discovery;

import com.mojang.authlib.GameProfile;
import net.goui.cosmicdungeon.gametest.FunctionGameTestSuite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class DiscoveryGameTests {
    private DiscoveryGameTests() {}
    public static void register(IEventBus bus) {
        var suite = new FunctionGameTestSuite(ResourceLocation.fromNamespaceAndPath("cosmicminimap","survey_environment"));
        suite.add(ResourceLocation.fromNamespaceAndPath("cosmicminimap","occluded_stacked_corridor"), DiscoveryGameTests::corridor);
        suite.add(ResourceLocation.fromNamespaceAndPath("cosmicminimap","discovery_save_scope"), DiscoveryGameTests::persistence);
        suite.add(ResourceLocation.fromNamespaceAndPath("cosmicminimap","party_positions"), net.goui.cosmicminimap.PartyPositionGameTests::roster);
        suite.register(bus);
    }

    private static void corridor(GameTestHelper test) {
        var level = test.getLevel();
        var anchor = test.absolutePos(BlockPos.ZERO);
        var chunk = new ChunkPos(anchor);
        var origin = new BlockPos(chunk.getMinBlockX()+2, anchor.getY()+6, chunk.getMinBlockZ()+2);
        var before = new LinkedHashMap<BlockPos,BlockState>();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(),"MapSurveyor"));
        int centerZ=5;
        try {
            // One 11x11 fixture entirely inside the test's loaded chunk. The roof of the lower
            // room is also the floor of the upper one. x=5 is a doorway and x=8 a blind turn.
            for (int x=0;x<=10;x++) for (int z=0;z<=10;z++) for (int y=-4;y<=3;y++) {
                var pos=origin.offset(x,y,z);
                before.put(pos,level.getBlockState(pos));
                boolean solid=y==-4 || y==0 || (y>0 && (x==5 && z!=centerZ || x==8 && z<=centerZ+1));
                level.setBlock(pos,(solid?Blocks.STONE:Blocks.AIR).defaultBlockState(),2);
            }
            var doorPos=origin.offset(5,1,centerZ);
            var door=Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.EAST);
            level.setBlock(doorPos,door,2);
            level.setBlock(doorPos.above(),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
            player.snapTo(origin.getX()+1.5,origin.getY()+1,origin.getZ()+centerZ+.5,-90,0);
            var tiles=new DiscoveryData.Tiles();
            var corridor=origin.offset(7,1,centerZ);
            survey(player,tiles,corridor);
            check(test,!tiles.geometry.containsKey(corridor.asLong()),"A closed door hides the far corridor");
            var underneath=origin.offset(4,-3,centerZ);
            survey(player,tiles,underneath);
            check(test,!tiles.geometry.containsKey(underneath.asLong()),"An intact floor hides the stacked room");
            level.setBlock(doorPos,door.setValue(DoorBlock.OPEN,true),2);
            level.setBlock(doorPos.above(),door.setValue(DoorBlock.OPEN,true).setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
            survey(player,tiles,corridor);
            check(test,tiles.geometry.containsKey(corridor.asLong()),"An open doorway reveals the visible corridor");
            check(test,(tiles.geometry.get(corridor.asLong()) & SurveyMath.EAST)!=0,"The visible wall edge is recorded");
            var blind=origin.offset(9,1,centerZ);
            survey(player,tiles,blind);
            check(test,!tiles.geometry.containsKey(blind.asLong()),"The blind turn hides cells beyond its wall");
            var step=origin.offset(3,0,centerZ);
            level.setBlock(step,Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.EAST),2);
            survey(player,tiles,step.above());
            check(test,(tiles.geometry.get(step.above().asLong()) >>> 4)==2,"A visible stair records its rising direction");
            var another=new DiscoveryData.Tiles();
            player.setYRot(90);
            survey(player,another,corridor);
            check(test,!another.geometry.containsKey(corridor.asLong()),"Looking away leaves the second survey blank");
            check(test,tiles.geometry.containsKey(corridor.asLong()),"The first survey retains the discovery");
            measure(test,player,origin);
        } finally {
            for (Map.Entry<BlockPos,BlockState> entry:before.entrySet()) level.setBlock(entry.getKey(),entry.getValue(),2);
        }
        test.succeed();
    }

    /** Measures the production survey and encoded payloads on a disposable, synchronous fixture.
     * Simulated ticks use a fixed column budget; timings are observations, never pass thresholds. */
    private static void measure(GameTestHelper test,FakePlayer player,BlockPos origin) {
        var data = new DiscoveryData();
        data.selectRun(17);
        String dim = player.level().dimension().location().toString();
        var context = new net.goui.cosmicminimap.MapContext(17,"survey_fixture",dim,dim);
        var session = new DiscoveryService.Session(player,context,data);
        player.setYRot(-90);
        // Finish the initial survey before taking an idle baseline, including the last pending packet.
        for (int i=0;i<64 && session.remaining>0;i++) { player.tickCount++; session.survey(Long.MAX_VALUE); }
        check(test,session.remaining==0,"Fixture completed a bounded initial sweep");
        while (session.nextPage(false)!=null) { }
        // The entire lower room was occluded during the initial sweep. Move into that room,
        // facing along its floor, and require a particular formerly hidden cell in an encoded delta.
        // Looking straight into an adjacent wall could leave no new forward-facing surfaces.
        var target=origin.offset(4,-3,5);
        check(test,!session.tiles.geometry.containsKey(target.asLong()),"The measurement target starts behind the intact floor");
        var idle = sample(session,20,target);
        check(test,idle.columns==4 && idle.packets==0,"A stationary player uses four fallback column probes and no deltas in 20 ticks: "+idle);
        player.snapTo(origin.getX()+1.5,origin.getY()-3,origin.getZ()+5.5,-90,0);
        // A measurement of the surveyed area covers its full bounded sweep, including the packet
        // cadence. It must never depend on the order of radial offsets at one particular deadline.
        int sweepTicks=(SurveyMath.COLUMNS.size()+27)/28+4;
        var moving = sample(session,sweepTicks,target);
        check(test, moving.columns>idle.columns && moving.columns<=sweepTicks*28,
                "Moving starts a bounded column sweep: "+moving);
        check(test,session.tiles.geometry.containsKey(target.asLong()) && moving.targetInPayload,
                "Entering the lower room reveals its target and sends it in a geometry delta: "+moving);
        check(test,moving.packets>0 && moving.wireBytes>0,"Moved survey produces encoded payload bytes: "+moving);
        int retained = session.tiles.geometry.size();
        data.selectRun(18);
        int retainedAfterReset=data.forPlayer(player.getUUID()).geometry.size();
        check(test,retained>0 && retainedAfterReset==0,"Retired geometry is absent when the instance space is reused");
        com.mojang.logging.LogUtils.getLogger().info(
                "[CosmicMinimap fixture] Idle (20 ticks) {}. Moving ({} ticks) {}. Retained cells before reset {}, after {}.",
                idle,sweepTicks,moving,retained,retainedAfterReset);
    }

    private record Measurement(int columns,int packets,int wireBytes,boolean targetInPayload,long elapsedNs) {}

    private static Measurement sample(DiscoveryService.Session session,int ticks,BlockPos target) {
        int columns=0,packets=0,wireBytes=0;
        boolean targetInPayload=false;
        long start=System.nanoTime();
        for(int i=0;i<ticks;i++) {
            session.player.tickCount++;
            columns+=session.survey(Long.MAX_VALUE);
            if ((session.player.tickCount & 3)!=0) continue;
            var packet=session.nextPage(false);
            if(packet==null) continue;
            var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),session.level.registryAccess());
            try {
                MapGeometryPacket.CODEC.encode(buf,packet);
                wireBytes+=buf.readableBytes();
                for (long cell : MapGeometryPacket.CODEC.decode(buf).cells()) {
                    if (cell==target.asLong()) targetInPayload=true;
                }
                packets++;
            } finally { buf.release(); }
        }
        return new Measurement(columns,packets,wireBytes,targetInPayload,System.nanoTime()-start);
    }

    private static void persistence(GameTestHelper test) {
        UUID a=UUID.randomUUID(), b=UUID.randomUUID();
        var key=new BlockPos(2,-14,9).asLong();
        var data=new DiscoveryData();
        data.selectRun(11);
        data.forPlayer(a).put(key,(byte)3);
        var loaded=DiscoveryData.read(data.write());
        loaded.selectRun(11);
        check(test,loaded.forPlayer(a).geometry.get(key)==3,"A reconnect or restart retains this player's geometry");
        check(test,!loaded.forPlayer(b).geometry.containsKey(key),"Another player has independent discovery");
        loaded.selectRun(12);
        check(test,!loaded.forPlayer(a).geometry.containsKey(key),"A new run in the same slot starts blank");
        test.succeed();
    }

    private static void survey(FakePlayer player,DiscoveryData.Tiles tiles,BlockPos column) {
        new LoadedSight(player).column(column.getX(),column.getZ(),tiles,(pos,flags) -> tiles.put(pos.asLong(),flags));
    }
    private static void check(GameTestHelper test,boolean ok,String message) { test.assertTrue(ok,Component.literal(message)); }
}
