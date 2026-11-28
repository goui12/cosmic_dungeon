package net.goui.cosmicdungeon.achievement.plantflags;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.goui.cosmicdungeon.dungeon.DungeonLifecycleService;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData.RunRecord;
import net.goui.cosmicdungeon.dungeon.d1.D1Members;
import net.goui.cosmicdungeon.dungeon.d1.D1RunData;
import net.goui.cosmicdungeon.dungeon.d1.WatsonMarkerData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Slot numbers match the one-based human/mercenary roster. All offsets are exactly five blocks horizontally. */
public final class WatsonFlagPads {
    private record Slot(int x, int z, Block wool, Block banner) {}
    private static final List<Slot> SLOTS = List.of(
            new Slot(0, -5, Blocks.RED_WOOL, Blocks.RED_BANNER),
            new Slot(4, -3, Blocks.ORANGE_WOOL, Blocks.ORANGE_BANNER),
            new Slot(4, 3, Blocks.YELLOW_WOOL, Blocks.YELLOW_BANNER),
            new Slot(0, 5, Blocks.LIME_WOOL, Blocks.LIME_BANNER),
            new Slot(-4, 3, Blocks.LIGHT_BLUE_WOOL, Blocks.LIGHT_BLUE_BANNER),
            new Slot(-4, -3, Blocks.PURPLE_WOOL, Blocks.PURPLE_BANNER));

    private WatsonFlagPads() {}

    static BlockPos preferred(BlockPos marker, int slot) {
        Slot layout = SLOTS.get(slot - 1);
        return marker.offset(layout.x(), -1, layout.z());
    }

    /** Freeze assignments once, even if a member later leaves and the live roster compacts. */
    public static void initialize(WatsonMarkerData.Site site, RunRecord run) {
        ServerLevel level = site.level();
        var data = D1RunData.get(level.getServer());
        for (int i = 0; i < run.orderedPlayers().size(); i++) {
            String key = slotKey(run.orderedPlayers().get(i));
            if (data.values(run.runId(), key).isEmpty()) data.setValue(run.runId(), key, Integer.toString(i + 1));
        }
        for (int slot = 1; slot <= SLOTS.size(); slot++) {
            var stored = storedPad(data, run.runId(), slot);
            var pos = stored.isPresent() ? stored.get() : chooseFloor(level, preferred(site.pos(), slot));
            if (pos == null || level.getBlockState(pos).hasBlockEntity()) {
                com.mojang.logging.LogUtils.getLogger().warn("Watson in run {} has no usable floor for flag slot {} at {}",
                        run.runId(), slot, preferred(site.pos(), slot));
                continue;
            }
            Block wool = SLOTS.get(slot - 1).wool();
            if (level.getBlockState(pos).is(wool) || level.setBlockAndUpdate(pos, wool.defaultBlockState())) {
                data.setValue(run.runId(), padKey(slot), Long.toString(pos.asLong()));
            }
        }
    }

    public static Optional<BlockPos> blockedColumn(ServerLevel level, BlockPos marker) {
        for (int slot = 1; slot <= SLOTS.size(); slot++) {
            BlockPos point = preferred(marker, slot);
            if (chooseFloor(level, point) == null) return Optional.of(point);
        }
        return Optional.empty();
    }

    /** Search within the same authored column. Never displace an inventory-bearing block or clear a ceiling. */
    private static BlockPos chooseFloor(ServerLevel level, BlockPos preferred) {
        for (int delta : new int[]{0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5}) {
            var at = preferred.above(delta);
            if (level.isOutsideBuildHeight(at) || level.isOutsideBuildHeight(at.above(2))
                    || !level.getWorldBorder().isWithinBounds(at) || level.getBlockState(at).hasBlockEntity()
                    || !level.getBlockState(at.above()).isAir() || !level.getBlockState(at.above(2)).isAir()) continue;
            return at;
        }
        return null;
    }

    private static String slotKey(UUID player) { return "watson_flag_slot:" + player; }
    private static String padKey(int slot) { return "watson_flag_pad:" + slot; }

    private static Optional<BlockPos> storedPad(D1RunData data, long runId, int slot) {
        var value = data.values(runId, padKey(slot));
        return value.isEmpty() ? Optional.empty() : Optional.of(BlockPos.of(Long.parseLong(value.getFirst())));
    }

    static boolean isPad(ServerLevel level, RunRecord run, BlockPos wool) {
        var site = WatsonMarkerData.runSite(level.getServer(), run);
        if (site.isEmpty() || site.get().level() != level) return false;
        var data = D1RunData.get(level.getServer());
        for (int slot = 1; slot <= SLOTS.size(); slot++) {
            if (storedPad(data, run.runId(), slot).filter(wool::equals).isPresent()) return true;
        }
        return false;
    }

    public static Optional<BlockPos> forPlayer(ServerPlayer player) {
        return DungeonLifecycleService.findActiveRunForPlayer(player).flatMap(run -> forPlayer(player, run));
    }

    public static Optional<BlockPos> forPlayer(ServerPlayer player, RunRecord run) {
        if (!D1Members.inside(player, run) || !run.dungeonId().equals("dungeon_1")) return Optional.empty();
        var site = WatsonMarkerData.runSite(player.level().getServer(), run);
        if (site.isEmpty() || site.get().level() != player.level()) return Optional.empty();
        var data = D1RunData.get(player.level().getServer());
        var assignment = data.values(run.runId(), slotKey(player.getUUID()));
        if (assignment.isEmpty()) return Optional.empty();
        int slot = Integer.parseInt(assignment.getFirst());
        return storedPad(data, run.runId(), slot)
                .filter(p -> player.level().hasChunkAt(p) && player.level().getBlockState(p).is(SLOTS.get(slot - 1).wool()));
    }

    public static boolean nearOwnPad(ServerPlayer player, RunRecord run) {
        return forPlayer(player, run).filter(p -> player.distanceToSqr(Vec3.atBottomCenterOf(p.above())) <= 25.0).isPresent();
    }

    static void plantHiredFlags(ServerPlayer hirer, RunRecord run, PlantFlagData flags) {
        var level = hirer.level();
        var objectives = D1RunData.get(level.getServer());
        for (var hire : run.mercenaries()) {
            if (!hire.hirer().equals(hirer.getUUID()) || flags.planted(run.runId()).contains(hire.id())) continue;
            var layout = SLOTS.get(hire.slot() - 1);
            var wool = storedPad(objectives, run.runId(), hire.slot());
            if (wool.isEmpty() || !level.getBlockState(wool.get()).is(layout.wool())) continue;
            var banner = wool.get().above();
            var state = level.getBlockState(banner);
            if (state.is(layout.banner()) || state.canBeReplaced() && level.setBlockAndUpdate(banner, layout.banner().defaultBlockState())) {
                flags.markPlanted(run.runId(), hire.id());
            }
        }
    }
}
