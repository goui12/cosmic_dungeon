package net.goui.cosmicdungeon.redstone.rf;

import java.io.IOException;
import net.goui.cosmicdungeon.dungeon.DungeonInstanceTestLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public final class RfLevelIsolationGameTest {
    private RfLevelIsolationGameTest() {}

    public static void run(GameTestHelper helper) {
        int hz = 975_072;
        var template = helper.getLevel();
        try (var first = new DungeonInstanceTestLevel(template, 1);
             var second = new DungeonInstanceTestLevel(template, 2)) {
            RfGameTests.check(helper, first.level() != null && second.level() != null
                    && first.level() != template && second.level() != template && first.level() != second.level(),
                    "Template and both temporary instance worlds are live and distinct");
            var a = RfBusManager.get(template);
            var b = RfBusManager.get(first.level());
            var c = RfBusManager.get(second.level());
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
        } catch (IOException failure) {
            throw new IllegalStateException("Could not open or retire an RF test instance", failure);
        }
        helper.succeed();
    }
}
