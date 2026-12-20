package net.goui.cosmicdungeon.door;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;

/** Detached chunk, so a test cannot close doors in a neighboring test structure. */
public final class InstanceDoorGameTests {
    private InstanceDoorGameTests() {}

    public static void initialDoors(GameTestHelper helper) {
        var chunk = new LevelChunk(helper.getLevel(), new ChunkPos(0, 0));
        var section = chunk.getSections()[1];
        var open = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.OPEN, true).setValue(DoorBlock.POWERED, true);
        for (int x = 2; x <= 3; x++) {
            section.setBlockState(x, 1, 1, open);
            section.setBlockState(x, 2, 1, open.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
        var hatch = Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(DoorBlock.OPEN, true);
        section.setBlockState(5, 1, 1, hatch);
        InstanceDoors.initialize(chunk, "run1");
        for (int x = 2; x <= 3; x++) for (int y = 1; y <= 2; y++) {
            var state = section.getBlockState(x, y, 1);
            helper.assertTrue(!state.getValue(DoorBlock.OPEN) && !state.getValue(DoorBlock.POWERED), net.minecraft.network.chat.Component.literal("Close both halves and clear power"));
        }
        helper.assertTrue(section.getBlockState(5, 1, 1) == hatch, net.minecraft.network.chat.Component.literal("Leave trapdoors intact"));
        section.setBlockState(2, 1, 1, open);
        InstanceDoors.initialize(chunk, "run1");
        helper.assertTrue(section.getBlockState(2, 1, 1) == open, net.minecraft.network.chat.Component.literal("A revisit preserves progress"));
        InstanceDoors.initialize(chunk, "run2");
        helper.assertTrue(!section.getBlockState(2, 1, 1).getValue(DoorBlock.OPEN), net.minecraft.network.chat.Component.literal("Another instance starts closed"));
        helper.succeed();
    }
}
