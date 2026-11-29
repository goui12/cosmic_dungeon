package net.goui.cosmicdungeon.redstone.rf;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Derived from loaded block entities. The wiring itself is saved by each block entity. */
@EventBusSubscriber(modid = "cosmicdungeon")
public final class RfBusManager {
    // Values contain coordinates and signals only. No references back to a level or block entity.
    private static final Map<ServerLevel, RfBusManager> LEVELS = new WeakHashMap<>();
    private final Int2ObjectOpenHashMap<Long2IntOpenHashMap> transmitters = new Int2ObjectOpenHashMap<>();
    private final Int2IntOpenHashMap signals = new Int2IntOpenHashMap();
    private final Int2ObjectOpenHashMap<Set<BlockPos>> receivers = new Int2ObjectOpenHashMap<>();
    private final IntOpenHashSet pending = new IntOpenHashSet();

    private RfBusManager() {}

    static RfBusManager get(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, ignored -> new RfBusManager());
    }

    int getSignal(int hz) {
        return signals.get(hz);
    }

    void update(BlockPos pos, int hz, int strength) {
        int signal = Math.clamp(strength, 0, 15);
        var sources = transmitters.get(hz);
        if (sources == null) {
            if (signal == 0) return;
            sources = new Long2IntOpenHashMap();
            transmitters.put(hz, sources);
        }
        long key = pos.asLong();
        int old = sources.get(key);
        if (old == signal) return;
        if (signal == 0) sources.remove(key);
        else sources.put(key, signal);

        int oldMax = getSignal(hz);
        int max = Math.max(signal, oldMax);
        if (signal < old && old == oldMax) {
            max = 0;
            for (int remaining : sources.values()) max = Math.max(max, remaining);
        }
        if (sources.isEmpty()) transmitters.remove(hz);
        if (max == 0) signals.remove(hz);
        else signals.put(hz, max);
        if ((oldMax > 0) != (max > 0)) pending.add(hz);
    }

    void registerReceiver(int hz, BlockPos pos) {
        receivers.computeIfAbsent(hz, ignored -> new HashSet<>()).add(pos.immutable());
    }

    void unregisterReceiver(int hz, BlockPos pos) {
        var positions = receivers.get(hz);
        if (positions != null && positions.remove(pos) && positions.isEmpty()) receivers.remove(hz);
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && !level.getServer().isStopped()) {
            var bus = LEVELS.get(level);
            if (bus != null) bus.deliver(level);
        }
    }

    void deliver(ServerLevel level) {
        if (pending.isEmpty()) return;
        int[] changed = pending.toIntArray();
        pending.clear();
        for (int hz : changed) {
            var positions = receivers.get(hz);
            if (positions == null) continue;
            // Native redstone callbacks may remove or retune receivers while notifying this frequency.
            for (BlockPos pos : Set.copyOf(positions)) {
                var chunks = level.getChunkSource();
                int x = pos.getX() >> 4;
                int z = pos.getZ() >> 4;
                if (!chunks.hasChunk(x, z)) continue;
                var chunk = chunks.getChunkNow(x, z);
                if (chunk != null && chunk.getBlockEntity(pos) instanceof RedstoneReceiverBE receiver
                        && !receiver.isRemoved() && receiver.getHz() == hz) {
                    receiver.reconcile(level, this);
                }
            }
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) LEVELS.remove(level);
    }
}
