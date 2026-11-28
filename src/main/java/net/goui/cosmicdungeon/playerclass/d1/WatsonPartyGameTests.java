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
                // Slot three is uphill. Slot four has an authored chest in its preferred column.
                f.place(4, 0, 3, Blocks.STONE.defaultBlockState());
                f.place(4, 2, 3, Blocks.AIR.defaultBlockState());
                f.place(0, -1, 5, Blocks.CHEST.defaultBlockState());
                f.place(-3, -1, 4, Blocks.STONE.defaultBlockState());
                f.place(-3, 0, 4, Blocks.AIR.defaultBlockState());
                f.place(-3, 1, 4, Blocks.AIR.defaultBlockState());
                WatsonMarkerData.get(f.level).place(anchor);
                var site = new WatsonMarkerData.Site(f.level, anchor);
                WatsonFlagPads.initialize(site, run);
                var ownerPad = WatsonFlagPads.forPlayer(f.player).orElseThrow();
                var hirePad = anchor.offset(4, -1, -3);
                f.check(f.level.getBlockState(ownerPad).is(Blocks.RED_WOOL) && f.level.getBlockState(hirePad).is(Blocks.ORANGE_WOOL)
                        && ownerPad.equals(anchor.offset(0, -1, -5)), "Each physical slot is five blocks from Watson and has a distinct color");

                f.check(f.level.getBlockState(anchor.offset(4, 0, 3)).is(Blocks.YELLOW_WOOL)
                        && f.level.getBlockState(anchor.offset(0, -1, 5)).is(Blocks.CHEST)
                        && f.level.getBlockState(anchor.offset(0, 0, 5)).isAir()
                        && f.level.getBlockState(anchor.offset(-3, -1, 4)).is(Blocks.LIME_WOOL),
                        "Sloped ground is supported and an authored chest remains accessible");
                f.level.removeBlock(ownerPad, false);
                WatsonFlagPads.reconcile(site, run, false);
                f.check(f.level.getBlockState(ownerPad).is(Blocks.RED_WOOL), "Destroyed objective wool is repaired in its own slot");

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
                var main = net.minecraft.world.InteractionHand.MAIN_HAND;
                var off = net.minecraft.world.InteractionHand.OFF_HAND;
                var marked = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RED_BANNER);
                net.goui.cosmicdungeon.playerclass.api.ClassItemUtil.attune(marked, "pyroclast", 1, 1, 0L);
                var plain = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RED_BANNER);
                f.player.setItemInHand(main, marked);
                f.player.setItemInHand(off, plain);
                var hit = new net.minecraft.world.phys.BlockHitResult(edge, net.minecraft.core.Direction.UP, ownerPad, false);
                var valid = new net.minecraft.world.item.context.UseOnContext(f.player, main, hit);
                PlantFlagEvents.onUse(new net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent(valid,
                        net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK));
                plain.useOn(new net.minecraft.world.item.context.UseOnContext(f.player, off, hit));
                f.check(f.level.getBlockState(ownerPad.above()).isAir() && flags.planted(f.id).isEmpty(),
                        "An unbound opposite-hand banner cannot spend an earlier click proof");
                marked.useOn(valid);
                PlantFlagEvents.finishPlacement(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post(() -> true, server));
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
