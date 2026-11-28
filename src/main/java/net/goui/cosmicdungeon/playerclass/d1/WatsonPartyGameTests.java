package net.goui.cosmicdungeon.playerclass.d1;

import net.goui.cosmicdungeon.achievement.plantflags.*;
import net.goui.cosmicdungeon.dungeon.d1.WatsonMarkerData;
import net.goui.cosmicdungeon.dungeon.d1.WatsonMarkerGameTests;
import net.goui.cosmicdungeon.mercenary.MercenaryRespawns;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class WatsonPartyGameTests {
    private WatsonPartyGameTests() {}

    public static void flagPads(GameTestHelper helper) {
        try (var f = new CosmicSpawnerGameTests.Fixture(helper, Long.MAX_VALUE - 7821)) {
            var server = f.level.getServer();
            var flags = PlantFlagData.get(server);
            var restoreIndex = WatsonMarkerGameTests.isolateIndex(f.level);
            var anchor = BlockPos.containing(f.origin);
            var run = f.runs.get(f.id);
            try {
                for (int[] offset : new int[][]{{0,-5},{4,-3},{4,3},{0,5},{-4,3},{-4,-3}}) {
                    f.place(offset[0], -1, offset[1], Blocks.STONE.defaultBlockState());
                    f.place(offset[0], 0, offset[1], Blocks.AIR.defaultBlockState());
                    f.place(offset[0], 1, offset[1], Blocks.AIR.defaultBlockState());
                }
                WatsonMarkerData.get(f.level).place(anchor);
                var site = new WatsonMarkerData.Site(f.level, anchor);
                WatsonFlagPads.initialize(site, run);
                var ownerPad = WatsonFlagPads.forPlayer(f.player).orElseThrow();
                var hirePad = anchor.offset(4, -1, -3);
                f.check(f.level.getBlockState(ownerPad).is(Blocks.RED_WOOL) && f.level.getBlockState(hirePad).is(Blocks.ORANGE_WOOL)
                        && ownerPad.equals(anchor.offset(0, -1, -5)), "Each physical slot is five blocks from Watson and has a distinct color");

                f.check(f.level.addFreshEntity(f.merc), "Original admitted mercenary joined");
                f.merc.die(f.merc.damageSources().generic());
                f.check(f.merc.dormant(), "Mercenary started resting");
                var edge = Vec3.atBottomCenterOf(ownerPad.above());
                f.player.setPos(edge.add(5.01, 0, 0));
                MercenaryRespawns.reviveAtPads(server, f.runs.get(f.id));
                f.check(f.merc.dormant(), "Outside the personal pad radius does not revive");
                f.player.setPos(edge.add(5.0, 0, 0));
                MercenaryRespawns.reviveAtPads(server, f.runs.get(f.id));
                f.check(!f.merc.dormant() && f.merc.getHealth() == f.merc.getMaxHealth()
                        && f.runs.get(f.id).mercenaryRests().isEmpty(), "Hirer reaching the five-block boundary revives the original mercenary");

                var attunement = new PlantedBannerAttunement("pyroclast", 1, 1, 0L);
                flags.initializeRun(f.id);
                PlantFlagService.recordFlagPlanted(f.player, hirePad.above(), attunement);
                f.check(flags.planted(f.id).isEmpty(), "A human cannot claim the hire's pad");
                f.level.setBlockAndUpdate(ownerPad.above(), Blocks.RED_BANNER.defaultBlockState());
                PlantFlagService.recordFlagPlanted(f.player, ownerPad.above(), attunement);
                f.check(flags.planted(f.id).containsAll(java.util.List.of(f.player.getUUID(), f.merc.getUUID()))
                        && f.level.getBlockState(hirePad.above()).is(Blocks.ORANGE_BANNER), "Valid personal plant places and records the hired flag");
            } finally {
                flags.clearRun(f.id);
                restoreIndex.run();
            }
        }
        helper.succeed();
    }
}
