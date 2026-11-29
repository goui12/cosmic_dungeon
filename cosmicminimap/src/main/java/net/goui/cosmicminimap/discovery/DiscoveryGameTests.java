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
        } finally {
            for (Map.Entry<BlockPos,BlockState> entry:before.entrySet()) level.setBlock(entry.getKey(),entry.getValue(),2);
        }
        test.succeed();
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
