package net.goui.cosmicminimap;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.goui.cosmicdungeon.dungeon.*;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = "cosmicminimap")
public final class MapRuns {
    private static final Map<UUID, MapContext> sent = new HashMap<>();
    private MapRuns() {}

    public static Optional<MapContext> current(ServerPlayer player) {
        var physical = player.level().dimension();
        var last = sent.get(player.getUUID());
        String dimension = physical.location().toString();
        boolean sameDimension = last != null && last.dimensionId().equals(dimension);
        if (!sameDimension && DungeonInstanceSlots.slotOf(physical).isEmpty()) return Optional.empty();
        var server = player.level().getServer();
        var registry = DungeonRunRegistryData.get(server);
        var run = sameDimension ? registry.getRun(last.runId()).orElse(null) : null;
        if (run == null) run = registry.findRunForInstanceDimension(physical).orElse(null);
        if (run == null || run.stateEnum() != DungeonRunState.ACTIVE || !run.containsDimension(physical) || !run.containsPlayer(player.getUUID())
                || run.isCompletionExited(player.getUUID()) || registry.starting(run.runId())) return Optional.empty();
        if (sameDimension && last.runId() == run.runId()) return Optional.of(last);
        var template = DungeonInstanceSlots.templateDimensionForPhysical(server, physical);
        if (template.equals(physical)) return Optional.empty();
        return Optional.of(new MapContext(run.runId(), run.dungeonId(), dimension, template.location().toString()));
    }

    private static boolean synchronize(ServerPlayer player, MapSessionPayload.Action action) {
        var next = current(player);
        var previous = sent.get(player.getUUID());
        boolean changed = !Objects.equals(previous, next.orElse(null));
        // A respawn can replace the ServerPlayer object while keeping the UUID, dimension and run.
        boolean refresh = action == MapSessionPayload.Action.RESPAWN && next.isPresent();
        if (!changed && (action == MapSessionPayload.Action.SYNC
                || action == MapSessionPayload.Action.RESPAWN && !refresh)) {
            next.ifPresent(context -> PartyPositions.send(player, context));
            return next.isPresent();
        }
        if (next.isPresent()) sent.put(player.getUUID(), next.get());
        else sent.remove(player.getUUID());
        PacketDistributor.sendToPlayer(player, new MapSessionPayload(next, action));
        if (changed || refresh) NeoForge.EVENT_BUS.post(new MapSessionChangedEvent(player, previous, next.orElse(null)));
        next.ifPresent(context -> PartyPositions.send(player, context));
        return next.isPresent();
    }

    @SubscribeEvent public static void entry(DungeonMapEntryEvent event) {
        synchronize(event.player(), MapSessionPayload.Action.ENTRY);
    }
    @SubscribeEvent public static void retired(DungeonRunRetiredEvent event) {
        NeoForge.EVENT_BUS.post(new MapRunRetiredEvent(event.server(), event.runId()));
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) synchronize(p, MapSessionPayload.Action.SYNC);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) synchronize(p, MapSessionPayload.Action.RESPAWN);
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) synchronize(p, MapSessionPayload.Action.SYNC);
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        // Catch removals within one dimension. No packets or registry lookups for idle overworld players.
        if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 10 == 0) synchronize(p, MapSessionPayload.Action.SYNC);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) sent.remove(p.getUUID());
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { sent.clear(); }
    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        var root = Commands.literal("map").executes(context -> {
            var p = context.getSource().getPlayerOrException();
            if (synchronize(p, MapSessionPayload.Action.TOGGLE)) return 1;
            context.getSource().sendFailure(Component.translatable("cosmicminimap.outside"));
            return 0;
        });
        NeoForge.EVENT_BUS.post(new MapCommandEvent(root));
        event.getDispatcher().register(root);
    }
}
