package net.goui.cosmicdungeon.achievement.plantflags;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.goui.cosmicdungeon.dungeon.DungeonLifecycleService;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData.RunRecord;
import net.goui.cosmicdungeon.dungeon.d1.D1Members;
import net.goui.cosmicdungeon.dungeon.d1.D1RunData;
import net.goui.cosmicdungeon.dungeon.d1.WatsonMarkerData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Slot numbers match the one-based human/mercenary roster. All offsets are exactly five blocks horizontally. */
public final class WatsonFlagPads {
    private record Slot(int x, int z, int alternateX, int alternateZ, Block wool, Block banner) {}
    private static final List<Slot> SLOTS = List.of(
            new Slot(0, -5, 3, -4, Blocks.RED_WOOL, Blocks.RED_BANNER),
            new Slot(4, -3, 5, 0, Blocks.ORANGE_WOOL, Blocks.ORANGE_BANNER),
            new Slot(4, 3, 3, 4, Blocks.YELLOW_WOOL, Blocks.YELLOW_BANNER),
            new Slot(0, 5, -3, 4, Blocks.LIME_WOOL, Blocks.LIME_BANNER),
            new Slot(-4, 3, -5, 0, Blocks.LIGHT_BLUE_WOOL, Blocks.LIGHT_BLUE_BANNER),
            new Slot(-4, -3, -3, -4, Blocks.PURPLE_WOOL, Blocks.PURPLE_BANNER));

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
        reconcile(site, run, true);
    }

    /** Repair fire/explosion damage and retry cleared obstructions without keeping a room loaded. */
    public static void reconcile(WatsonMarkerData.Site site, RunRecord run, boolean initializing) {
        var level = site.level();
        var data = D1RunData.get(level.getServer());
        for (int slot = 1; slot <= SLOTS.size(); slot++) {
            var layout = SLOTS.get(slot - 1);
            var stored = storedPad(data, run.runId(), slot).orElse(null);
            if (!initializing && !level.hasChunkAt(stored == null ? site.pos() : stored)) continue;
            if (stored != null && level.getBlockState(stored).is(layout.wool())
                    && clearAbove(level, stored, true)) continue;
            // A previously verified floor can be restored if a blast or fire removed its wool.
            var pos = stored != null && level.getBlockState(stored).isAir() && clearAbove(level, stored, false)
                    && !level.getBlockState(stored.below()).hasBlockEntity()
                    ? stored : locate(level, site.pos(), slot, !initializing);
            if (pos == null) {
                if (data.recordUnique(run.runId(), "watson_blocked_flag_slots", Integer.toString(slot))) {
                    var message = "Watson flag slot " + slot + " in run " + run.runId()
                            + " needs clear, solid ground near " + preferred(site.pos(), slot).toShortString() + ".";
                    com.mojang.logging.LogUtils.getLogger().warn("{}", message);
                    for (var player : level.getServer().getPlayerList().getPlayers()) {
                        if (net.goui.cosmicdungeon.auth.AccessPolicy.isDeveloper(player))
                            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(message));
                    }
                }
                continue;
            }
            var ground = level.getBlockState(pos);
            if (ground.is(layout.wool()) || level.setBlockAndUpdate(pos, layout.wool().defaultBlockState())) {
                if (!pos.equals(stored)) {
                    String originalKey = "watson_flag_ground:" + slot;
                    var originalGround = data.values(run.runId(), originalKey);
                    var ops = level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
                    if (stored != null && level.hasChunkAt(stored) && level.getBlockState(stored).is(layout.wool())
                            && !originalGround.isEmpty()) {
                        var encoded = com.google.gson.JsonParser.parseString(originalGround.getFirst());
                        net.minecraft.world.level.block.state.BlockState.CODEC.parse(ops, encoded).result()
                                .ifPresent(old -> level.setBlockAndUpdate(stored, old));
                    }
                    var encoded = net.minecraft.world.level.block.state.BlockState.CODEC.encodeStart(ops, ground).getOrThrow();
                    data.setValue(run.runId(), originalKey, encoded.toString());
                    data.setValue(run.runId(), padKey(slot), Long.toString(pos.asLong()));
                }
                data.removeUnique(run.runId(), "watson_blocked_flag_slots", Integer.toString(slot));
            }
        }
    }

    public static Optional<BlockPos> blockedColumn(ServerLevel level, BlockPos marker) {
        for (int slot = 1; slot <= SLOTS.size(); slot++) {
            if (locate(level, marker, slot, false) == null) return Optional.of(preferred(marker, slot));
        }
        return Optional.empty();
    }

    public record PreviewFlag(BlockPos position, Block banner) {}

    /** Resolve the same six floor sites on the local template copy without placing any blocks. */
    public static List<PreviewFlag> previewFlags(Level level, BlockPos marker) {
        List<PreviewFlag> flags = new ArrayList<>(SLOTS.size());
        for (int slot = 1; slot <= SLOTS.size(); slot++) {
            BlockPos floor = locate(level, marker, slot, true);
            if (floor != null) flags.add(new PreviewFlag(floor.above(), SLOTS.get(slot - 1).banner()));
        }
        return List.copyOf(flags);
    }

    private static boolean clearAbove(Level level, BlockPos at, boolean allowPlantedBanner) {
        var feet = level.getBlockState(at.above());
        return (feet.isAir() || allowPlantedBanner && feet.getBlock() instanceof net.minecraft.world.level.block.BannerBlock)
                && level.getBlockState(at.above(2)).isAir();
    }

    /** Two exclusive columns per slot lie on the same five-block ring. Search real surfaces before moving the pad. */
    private static BlockPos locate(Level level, BlockPos marker, int slot, boolean loadedOnly) {
        var layout = SLOTS.get(slot - 1);
        var first = preferred(marker, slot);
        var alternate = marker.offset(layout.alternateX(), -1, layout.alternateZ());
        for (var column : List.of(first, alternate)) {
            if (loadedOnly && !level.hasChunkAt(column)) continue;
            for (int delta : HEIGHT_OFFSETS) {
                var at = column.above(delta);
                if (level.isOutsideBuildHeight(at) || level.isOutsideBuildHeight(at.above(2))
                        || !level.getWorldBorder().isWithinBounds(at)) continue;
                var floor = level.getBlockState(at);
                if (floor.hasBlockEntity() || !floor.getFluidState().isEmpty() || !floor.isFaceSturdy(level, at, Direction.UP)
                        || level.getBlockState(at.below()).hasBlockEntity() || !clearAbove(level, at, false)) continue;
                return at;
            }
        }
        return null;
    }

    private static final int[] HEIGHT_OFFSETS = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5};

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
        if (run.mercenaries().isEmpty()) return;
        var site = WatsonMarkerData.runSite(hirer.level().getServer(), run);
        if (site.isEmpty()) return;
        var level = site.get().level();
        var objectives = D1RunData.get(level.getServer());
        for (var hire : run.mercenaries()) {
            if (!hire.hirer().equals(hirer.getUUID()) || flags.planted(run.runId()).contains(hire.id())) continue;
            var layout = SLOTS.get(hire.slot() - 1);
            var wool = storedPad(objectives, run.runId(), hire.slot());
            if (wool.isEmpty() || !level.hasChunkAt(wool.get()) || !level.getBlockState(wool.get()).is(layout.wool())) continue;
            var banner = wool.get().above();
            var state = level.getBlockState(banner);
            if (state.is(layout.banner()) || state.canBeReplaced() && level.setBlockAndUpdate(banner, layout.banner().defaultBlockState())) {
                flags.markPlanted(run.runId(), hire.id());
            }
        }
    }
}
