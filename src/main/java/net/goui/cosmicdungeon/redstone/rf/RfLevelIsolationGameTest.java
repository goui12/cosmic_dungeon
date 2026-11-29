package net.goui.cosmicdungeon.redstone.rf;

import net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

public final class RfLevelIsolationGameTest {
    private RfLevelIsolationGameTest() {}

    public static void run(GameTestHelper helper) {
        int hz = 975_072;
        var server = helper.getLevel().getServer();
        var template = server.getLevel(ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "dungeon_1")));
        var first = server.getLevel(DungeonInstanceSlots.primary(1));
        var second = server.getLevel(DungeonInstanceSlots.primary(2));
        RfGameTests.check(helper, template != null && first != null && second != null, "Template and both instance worlds exist");
        var a = RfBusManager.get(template);
        var b = RfBusManager.get(first);
        var c = RfBusManager.get(second);
        var pos = new BlockPos(623, -13, 143);
        try {
            a.update(pos, hz, 15);
            b.update(pos, hz, 6);
            RfGameTests.check(helper, a.getSignal(hz) == 15 && b.getSignal(hz) == 6 && c.getSignal(hz) == 0,
                    "Same coordinate and frequency belong to three separate physical levels");
            a.update(pos, hz, 0);
            RfGameTests.check(helper, b.getSignal(hz) == 6, "Removing a template contribution leaves the run live");
        } finally {
            a.update(pos, hz, 0);
            b.update(pos, hz, 0);
        }
        helper.succeed();
    }
}
