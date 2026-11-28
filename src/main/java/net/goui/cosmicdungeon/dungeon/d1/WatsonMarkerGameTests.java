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
        var first = server.getLevel(templates.getFirst());
        var second = server.getLevel(templates.getLast());
        var pos = new BlockPos(0, 220, 0);
        var other = pos.offset(10, 0, 0);
        var original = first.getBlockState(pos);
        var previous = second.getBlockState(other);
        var restoreFirst = isolateIndex(first);
        var restoreSecond = isolateIndex(second);
        var marker = ModBlocks.JOHN_WATSON.get();
        try {
            first.setBlockAndUpdate(pos, marker.defaultBlockState());
            var site = WatsonMarkerData.templateSite(server).orElseThrow();
            helper.assertTrue(site.matches(first, pos), Component.literal("Template index records the physical marker"));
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
            first.setBlockAndUpdate(pos, original);
            second.setBlockAndUpdate(other, previous);
            restoreFirst.run();
            restoreSecond.run();
        }
        helper.succeed();
    }
}
