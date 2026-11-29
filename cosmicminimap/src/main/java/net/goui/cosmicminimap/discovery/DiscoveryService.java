package net.goui.cosmicminimap.discovery;

import it.unimi.dsi.fastutil.longs.Long2ByteLinkedOpenHashMap;
import net.goui.cosmicminimap.MapContext;
import net.goui.cosmicminimap.MapRunRetiredEvent;
import net.goui.cosmicminimap.MapRuns;
import net.goui.cosmicminimap.MapSessionChangedEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = "cosmicminimap")
public final class DiscoveryService {
    private static final Map<UUID, Session> sessions = new LinkedHashMap<>();
    private static final int COLUMNS_PER_SLICE = 28;
    private static final long GLOBAL_BUDGET_NS = 1_500_000L;
    private static int rotation;
    private DiscoveryService() {}

    public static boolean hasDiscovered(ServerPlayer player, MapContext context, BlockPos feet) {
        if (MapRuns.current(player).filter(context::equals).isEmpty()) return false;
        var session = sessions.get(player.getUUID());
        if (session != null && session.context.equals(context)) return session.tiles.geometry.containsKey(feet.asLong());
        // Other lifecycle listeners may ask during the same event, before our replay queue exists.
        return DiscoveryData.forRun(player.level(), context.runId()).forPlayer(player.getUUID()).geometry.containsKey(feet.asLong());
    }

    @SubscribeEvent public static void changed(MapSessionChangedEvent event) {
        var player = event.player();
        sessions.remove(player.getUUID());
        event.current().ifPresent(context -> {
            var session = new Session(player, context);
            sessions.put(player.getUUID(), session);
            session.flush(true);
        });
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sessions.remove(player.getUUID());
    }
    @SubscribeEvent public static void retired(MapRunRetiredEvent event) {
        sessions.values().removeIf(session -> session.context.runId() == event.runId());
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { sessions.clear(); rotation = 0; }

    @SubscribeEvent public static void notify(BlockEvent.NeighborNotifyEvent event) {
        invalidate(event.getLevel(), event.getPos());
    }
    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent event) { invalidate(event.getLevel(), event.getPos()); }
    @SubscribeEvent public static void breakBlock(BlockEvent.BreakEvent event) { invalidate(event.getLevel(), event.getPos()); }
    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock event) {
        invalidate(event.getLevel(), event.getPos());
    }
    private static void invalidate(Object level, BlockPos p) {
        if (sessions.isEmpty() || !(level instanceof ServerLevel)) return;
        for (var session : sessions.values())
            if (session.level == level && session.player.blockPosition().distSqr(p) <= 18 * 18) session.invalidate();
    }

    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        if (sessions.isEmpty()) return;
        var active = new ArrayList<>(sessions.values());
        int first = Math.floorMod(rotation++, active.size());
        long deadline = System.nanoTime() + GLOBAL_BUDGET_NS;
        for (int n = 0; n < active.size(); n++) {
            var session = active.get((first + n) % active.size());
            if (session.level != session.player.level() || session.player.isRemoved()
                    || MapRuns.current(session.player).filter(session.context::equals).isEmpty()) continue;
            if (System.nanoTime() < deadline) session.survey(deadline);
            if ((session.player.tickCount & 3) == 0) session.flush(false);
        }
    }

    static final class Session {
        final ServerPlayer player;
        final ServerLevel level;
        final MapContext context;
        final DiscoveryData data;
        final DiscoveryData.Tiles tiles;
        final Long2ByteLinkedOpenHashMap pending = new Long2ByteLinkedOpenHashMap();
        // A stable insertion-order index permits bounded replay while exploration is adding more cells.
        final int replayEnd;
        int replay, cursor, remaining;
        Vec3 eye, forward;

        Session(ServerPlayer player, MapContext context) {
            this(player, context, DiscoveryData.forRun(player.level(), context.runId()));
        }

        Session(ServerPlayer player, MapContext context, DiscoveryData data) {
            this.player = player;
            this.level = player.level();
            this.context = context;
            this.data = data;
            tiles = data.forPlayer(player.getUUID());
            replayEnd = tiles.order.size();
            invalidate();
        }

        void invalidate() { remaining = SurveyMath.COLUMNS.size(); }

        int survey(long deadline) {
            Vec3 now = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            if (eye == null || now.distanceToSqr(eye) > 0.0625 || look.dot(forward) < 0.9986) {
                if (eye == null || now.distanceToSqr(eye) > 64) cursor = 0;
                eye = now;
                forward = look;
                invalidate();
            }
            // Periodically revisit one column for silent world edits, e.g. administrative fill flags.
            int limit = remaining > 0 ? Math.min(remaining, COLUMNS_PER_SLICE) : (player.tickCount % 5 == 0 ? 1 : 0);
            if (limit == 0) return 0;
            int cx = player.blockPosition().getX(), cz = player.blockPosition().getZ();
            var sight = new LoadedSight(player);
            for (int n = 0; n < limit; n++) {
                var offset = SurveyMath.COLUMNS.get(cursor);
                cursor = (cursor + 1) % SurveyMath.COLUMNS.size();
                sight.column(cx + offset.x(), cz + offset.z(), tiles, this::record);
                if (remaining > 0) remaining--;
                if (System.nanoTime() >= deadline) return n + 1;
            }
            return limit;
        }

        void record(BlockPos feet, byte flags) {
            long pos = feet.asLong();
            boolean fresh = !tiles.geometry.containsKey(pos);
            if (!tiles.put(pos, flags)) return;
            data.setDirty();
            pending.put(pos, flags);
            if (fresh) NeoForge.EVENT_BUS.post(new MapCellDiscoveredEvent(player, context, feet));
        }

        void flush(boolean reset) {
            var packet = nextPage(reset);
            if (packet != null) PacketDistributor.sendToPlayer(player, packet);
        }

        MapGeometryPacket nextPage(boolean reset) {
            int size = Math.min(MapGeometryPacket.LIMIT, pending.size() + replayEnd - replay);
            if (!reset && size == 0) return null;
            long[] positions = new long[size];
            byte[] flags = new byte[size];
            // Live changes take priority. Replayed tiles read the latest flags, even when edited mid-replay.
            for (int i = 0; i < size; i++) {
                long pos;
                if (!pending.isEmpty()) {
                    pos = pending.firstLongKey();
                    pending.removeFirstByte();
                } else pos = tiles.order.getLong(replay++);
                positions[i] = pos;
                flags[i] = tiles.geometry.get(pos);
            }
            return new MapGeometryPacket(context.runId(), context.dimensionId(), reset, positions, flags);
        }
    }
}
