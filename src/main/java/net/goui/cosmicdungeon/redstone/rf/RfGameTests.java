package net.goui.cosmicdungeon.redstone.rf;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.goui.cosmicdungeon.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;

public final class RfGameTests {
    private static final int HZ = 975_071;
    private RfGameTests() {}

    static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) throw helper.assertionException(Component.literal(message));
    }

    public static void chunkUnload(GameTestHelper helper) {
        var f = new Fixture(helper);
        f.guarded(f::place);
        helper.runAtTickTime(4, () -> f.guarded(f::release));
        // No delayed task survives the native GameTest, and the observer is removed on failure too.
        for (int tick = 5; tick <= 400; tick++) {
            helper.runAtTickTime(tick, () -> f.guarded(f::observe));
        }
    }

    private static final class Fixture {
        final GameTestHelper helper;
        final ServerLevel level;
        final ChunkPos remote;
        final BlockPos powered, unpowered, remoteReceiver, marker, localTx, localRx;
        final Map<BlockPos, BlockState> originals = new LinkedHashMap<>();
        final Consumer<ChunkEvent.Load> onLoad;
        final Consumer<ChunkEvent.Unload> onUnload;
        RedstoneTransmitterBE poweredBE, unpoweredBE;
        int loads, unloads, quietTicks, maxIdleTickers;
        boolean ticket, watching, reloading, awaitingRetune, closed;
        long reloadTick;

        Fixture(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel();
            var anchor = helper.absolutePos(BlockPos.ZERO);
            var near = new ChunkPos(anchor);
            // GameTest holds its own chunk. A remote chunk gets only our temporary ticket.
            remote = new ChunkPos(near.x + 64, near.z + 64);
            powered = new BlockPos(remote.getMinBlockX() + 5, anchor.getY() + 20, remote.getMinBlockZ() + 5);
            unpowered = powered.east(4);
            remoteReceiver = powered.south(4);
            marker = powered.south(6);
            localTx = new BlockPos(near.getMinBlockX() + 5, powered.getY() + 4, near.getMinBlockZ() + 5);
            localRx = localTx.east(4);
            onLoad = e -> { if (e.getLevel() == level && remote.equals(e.getChunk().getPos())) loads++; };
            onUnload = e -> { if (e.getLevel() == level && remote.equals(e.getChunk().getPos())) unloads++; };
        }

        void guarded(Runnable step) {
            if (closed) return;
            try {
                step.run();
            } catch (RuntimeException | Error failure) {
                close();
                throw failure;
            }
        }

        void put(BlockPos pos, BlockState state) {
            originals.computeIfAbsent(pos, level::getBlockState);
            level.setBlock(pos, state, Block.UPDATE_ALL);
        }

        void receiver(BlockPos pos, int hz) {
            put(pos.below(), Blocks.STONE.defaultBlockState());
            put(pos, ModBlocks.REDSTONE_RECEIVER.get().defaultBlockState().setValue(RedstoneReceiverBlock.FACING, Direction.UP));
            ((RedstoneReceiverBE) level.getBlockEntity(pos)).setHz(level, hz);
        }

        RedstoneTransmitterBE transmitter(BlockPos pos, int hz) {
            put(pos, ModBlocks.REDSTONE_TRANSMITTER.get().defaultBlockState());
            var be = (RedstoneTransmitterBE) level.getBlockEntity(pos);
            be.setHz(level, hz);
            return be;
        }

        void place() {
            check(helper, level.getChunkSource().getChunkNow(remote.x, remote.z) == null,
                    "RF test starts outside all other loaded chunks");
            ticket = level.setChunkForced(remote.x, remote.z, true);
            check(helper, ticket, "RF test owns the remote ticket");
            poweredBE = transmitter(powered, HZ);
            unpoweredBE = transmitter(unpowered, HZ);
            transmitter(localTx, HZ + 1);
            receiver(localRx, HZ);
            receiver(remoteReceiver, HZ + 1);
            put(marker, Blocks.FURNACE.defaultBlockState());
            put(powered.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            put(localTx.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            NeoForge.EVENT_BUS.addListener(onLoad);
            NeoForge.EVENT_BUS.addListener(onUnload);
            watching = true;
        }

        boolean lit(BlockPos pos) {
            return level.getBlockState(pos).getValue(RedstoneReceiverBlock.POWERED);
        }

        void release() {
            check(helper, lit(localRx) && lit(remoteReceiver), "Both directions transmit before unload");
            check(helper, markerTickers() == 1, "One native furnace ticker registered in the held chunk");
            level.setChunkForced(remote.x, remote.z, false);
            ticket = false;
        }

        void observe() {
            long tick = helper.getTick();
            check(helper, tick < 400, "Remote chunk did not finish the unload/reload cycle before the deadline");
            if (awaitingRetune) {
                check(helper, !lit(remoteReceiver), "A stale frequency notification cannot repower a retuned receiver");
                close();
                helper.succeed();
                return;
            }
            if (reloading) {
                if (tick >= reloadTick + 3) verifyReload();
                return;
            }
            if (unloads == 0) return;
            check(helper, loads == 0, "RF cleanup or notification reloaded the remote chunk");
            boolean absent = level.getChunkSource().getChunkNow(remote.x, remote.z) == null;
            if (quietTicks == 0 && !absent) return;
            check(helper, absent, "Remote chunk stayed absent during the idle interval");
            quietTicks++;
            if (quietTicks == 2) {
                // Repeat actual BE disposal while the chunk is absent. Probes never request a chunk.
                poweredBE.setRemoved();
                unpoweredBE.setRemoved();
                check(helper, level.getChunkSource().getChunkNow(remote.x, remote.z) == null,
                        "Repeated powered and unpowered RF disposal must not request the chunk");
                check(helper, !lit(localRx), "Unloading a powered source clears its loaded receiver");
                put(localTx.west(), Blocks.AIR.defaultBlockState());
            }
            if (quietTicks > 2) {
                maxIdleTickers = Math.max(maxIdleTickers, markerTickers());
                check(helper, maxIdleTickers == 0, "No repeated native ticker registrations while idle");
            }
            if (quietTicks < 60) return;
            check(helper, unloads == 1, "Exactly one natural chunk unload");
            LogUtils.getLogger().info("RF unload regression: natural unloads={}, unexpected reloads={}, idle ticks={}, max idle fixture tickers={}",
                    unloads, loads, quietTicks, maxIdleTickers);
            reloading = true;
            reloadTick = tick;
            ticket = level.setChunkForced(remote.x, remote.z, true);
            check(helper, ticket, "Deliberate reload reacquired the ticket");
        }

        @SuppressWarnings("unchecked")
        int markerTickers() {
            try {
                Field field = Level.class.getDeclaredField("blockEntityTickers");
                field.setAccessible(true);
                var tickers = (List<TickingBlockEntity>) field.get(level);
                return (int) tickers.stream().filter(t -> t.getPos().equals(marker)).count();
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("Failed to inspect the native ticker list in the development GameTest", ex);
            }
        }

        void verifyReload() {
            check(helper, loads == 1 && markerTickers() == 1, "One deliberate reload and one native fixture ticker");
            check(helper, lit(localRx) && !lit(remoteReceiver), "Reload restores the source and reconciles the unloaded receiver");
            var remoteRx = (RedstoneReceiverBE) level.getBlockEntity(remoteReceiver);
            check(helper, remoteRx.getHz() == HZ + 1 && remoteRx.getBlockState().getValue(RedstoneReceiverBlock.FACING) == Direction.UP,
                    "Saved receiver frequency and orientation survive reload");
            var a = (RedstoneTransmitterBE) level.getBlockEntity(powered);
            var b = (RedstoneTransmitterBE) level.getBlockEntity(unpowered);
            check(helper, a != poweredBE && b != unpoweredBE && a.getHz() == HZ && b.getHz() == HZ,
                    "Both transmitters reconstruct from saved wiring");
            var bus = RfBusManager.get(level);
            put(unpowered.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            a.setHz(level, HZ + 2);
            check(helper, bus.getSignal(HZ) == 15 && bus.getSignal(HZ + 2) == 15, "Retune retains the other source");
            a.setHz(level, HZ);
            put(powered, Blocks.AIR.defaultBlockState());
            check(helper, bus.getSignal(HZ) == 15 && bus.getSignal(HZ + 2) == 0, "Break preserves the remaining transmitter");
            put(unpowered, Blocks.STONE.defaultBlockState());
            check(helper, bus.getSignal(HZ) == 0, "Replacing the last source clears the frequency");
            put(localTx.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            remoteRx.setHz(level, HZ + 2);
            awaitingRetune = true;
        }

        void close() {
            if (closed) return;
            closed = true;
            if (watching) {
                NeoForge.EVENT_BUS.unregister(onLoad);
                NeoForge.EVENT_BUS.unregister(onUnload);
            }
            // Cleanup deliberately loads the owned fixture only if setup changed that chunk.
            if (!originals.isEmpty() && !ticket) ticket = level.setChunkForced(remote.x, remote.z, true);
            try {
                var entries = List.copyOf(originals.entrySet());
                for (var entry : entries.reversed()) level.setBlock(entry.getKey(), entry.getValue(), Block.UPDATE_ALL);
            } finally {
                if (ticket) level.setChunkForced(remote.x, remote.z, false);
            }
        }
    }
}
