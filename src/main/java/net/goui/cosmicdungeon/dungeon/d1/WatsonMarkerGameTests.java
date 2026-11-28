package net.goui.cosmicdungeon.dungeon.d1;

import com.mojang.serialization.JsonOps;
import net.goui.cosmicdungeon.block.ModBlocks;
import net.goui.cosmicdungeon.block.custom.JohnWatsonBlock;
import net.goui.cosmicdungeon.dungeon.DungeonDefinitions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class WatsonMarkerGameTests {
    private WatsonMarkerGameTests() {}

    /** GameTest fixtures own temporary indexes; restore the world's original object and dirty state. */
    public static Runnable isolateIndex(ServerLevel level) {
        var previous = WatsonMarkerData.get(level);
        var blank = new com.google.gson.JsonObject();
        blank.addProperty("authored", false);
        level.getDataStorage().set(WatsonMarkerData.TYPE, WatsonMarkerData.CODEC.parse(JsonOps.INSTANCE, blank).getOrThrow());
        return () -> level.getDataStorage().set(WatsonMarkerData.TYPE, previous);
    }

    public static void authoring(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var templates = DungeonDefinitions.DUNGEON_1.dimensions();
        var firstKey = templates.getFirst();
        var secondKey = templates.getLast();
        var levels = server.forgeGetWorldMap();
        // Vanilla GameTestServer chooses the flat preset and omits custom template dimension keys.
        // Borrow the real, distinct vanilla worlds for this synchronous lookup; never tick them twice.
        var nether = java.util.Objects.requireNonNull(server.getLevel(net.minecraft.world.level.Level.NETHER),
                "The native test needs the flat preset's Nether");
        var previousFirst = levels.putIfAbsent(firstKey, helper.getLevel());
        var previousSecond = levels.putIfAbsent(secondKey, nether);
        try {
            exercisePair(helper, server.getLevel(firstKey), server.getLevel(secondKey));
        } finally {
            if (previousSecond == null) levels.remove(secondKey, nether);
            if (previousFirst == null) levels.remove(firstKey, helper.getLevel());
        }
        helper.succeed();
    }

    private record Changed(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState before) {}

    private static void write(java.util.List<Changed> changes, ServerLevel level, BlockPos pos, net.minecraft.world.level.block.Block block) {
        var old = level.getBlockState(pos);
        if (old.hasBlockEntity()) throw new IllegalStateException("Watson fixture would disturb a block entity at " + pos);
        changes.add(new Changed(level, pos, old));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
    }

    private static void prepareFloor(java.util.List<Changed> changes, ServerLevel level, BlockPos anchor) {
        for (var offset : new int[][]{{0, 0}, {0,-5}, {4,-3}, {4,3}, {0,5}, {-4,3}, {-4,-3}}) {
            var feet = anchor.offset(offset[0], 0, offset[1]);
            write(changes, level, feet.below(), Blocks.STONE);
            write(changes, level, feet, Blocks.AIR);
            write(changes, level, feet.above(), Blocks.AIR);
        }
    }

    private static void exercisePair(GameTestHelper helper, ServerLevel first, ServerLevel second) {
        var server = first.getServer();
        helper.assertTrue(first != second, Component.literal("Each template lookup names a different physical world"));
        var pos = new BlockPos(0, 112, 0);
        var other = pos.offset(10, 0, 0);
        var changes = new java.util.ArrayList<Changed>();
        var restoreFirst = isolateIndex(first);
        var restoreSecond = isolateIndex(second);
        var marker = ModBlocks.JOHN_WATSON.get();
        try {
            prepareFloor(changes, first, pos);
            prepareFloor(changes, second, other);
            helper.assertTrue(net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads.blockedColumn(first, pos).isEmpty()
                    && net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads.blockedColumn(second, other).isEmpty(),
                    Component.literal("Both candidate rooms have six grounded positions"));
            first.setBlockAndUpdate(pos, marker.defaultBlockState());
            var site = WatsonMarkerData.templateSite(server).orElseThrow();
            helper.assertTrue(site.matches(first, pos), Component.literal("Template index records the physical marker"));
            var flags = net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads.previewFlags(first, pos);
            helper.assertTrue(flags.stream().map(flag -> flag.banner()).toList().equals(java.util.List.of(
                    Blocks.RED_BANNER, Blocks.ORANGE_BANNER, Blocks.YELLOW_BANNER, Blocks.LIME_BANNER,
                    Blocks.LIGHT_BLUE_BANNER, Blocks.PURPLE_BANNER)), Component.literal("Six generic banners use the slot colors"));
            helper.assertTrue(flags.stream().allMatch(flag -> pos.distSqr(flag.position()) == 25
                    && first.getBlockState(flag.position()).isAir() && first.getBlockState(flag.position().below()).is(Blocks.STONE)),
                    Component.literal("Preview flags stand on the actual slot floors without writing template blocks"));
            var error = JohnWatsonBlock.duplicate(site);
            helper.assertTrue(error.getString().contains(pos.toShortString())
                    && error.getSiblings().stream().anyMatch(part -> part.getStyle().getClickEvent() instanceof ClickEvent.RunCommand),
                    Component.literal("Duplicate placement identifies the original and links to it"));
            second.setBlockAndUpdate(other, marker.defaultBlockState());
            helper.assertTrue(!second.getBlockState(other).is(marker) && WatsonMarkerData.templateSite(server).orElseThrow().equals(site),
                    Component.literal("The Nether and primary template share one Watson"));
            var saved = WatsonMarkerData.CODEC.encodeStart(JsonOps.INSTANCE, WatsonMarkerData.get(first)).getOrThrow();
            first.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            second.setBlockAndUpdate(other, marker.defaultBlockState());
            helper.assertTrue(WatsonMarkerData.templateSite(server).orElseThrow().matches(second, other)
                    && WatsonMarkerData.CODEC.encodeStart(JsonOps.INSTANCE, WatsonMarkerData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow())
                        .getOrThrow().equals(saved) && saved.getAsJsonObject().has("marker"),
                    Component.literal("Breaking frees the location and a previously saved template index remains unchanged"));
        } finally {
            for (var change : changes.reversed()) change.level().setBlockAndUpdate(change.pos(), change.before());
            restoreFirst.run();
            restoreSecond.run();
        }
    }
}
