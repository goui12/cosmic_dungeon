package net.goui.cosmicminimap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData;
import net.goui.cosmicdungeon.dungeon.DungeonRunState;
import net.goui.cosmicdungeon.mercenary.MercenaryEntity;
import net.goui.cosmicdungeon.mercenary.MercenaryLifecycle;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-selected roster for exactly one map session. Empty snapshots also clear stale markers. */
public record PartyPositions(long runId, String dimension, List<Dot> dots) implements CustomPacketPayload {
    static final int CAP = 6;
    public record Dot(UUID id, boolean mercenary, double x, double y, double z) {
        static Dot of(Entity entity) {
            return new Dot(entity.getUUID(), entity instanceof MercenaryEntity, entity.getX(), entity.getY(), entity.getZ());
        }
    }
    public PartyPositions {
        dots = List.copyOf(dots);
        if (runId <= 0 || dimension.isBlank() || dimension.length() > 256 || dots.size() > CAP)
            throw new IllegalArgumentException("Invalid map session or party size");
        var ids = new HashSet<UUID>();
        for (var dot : dots) {
            if (dot.id == null || !ids.add(dot.id) || !Double.isFinite(dot.x) || !Double.isFinite(dot.y)
                    || !Double.isFinite(dot.z)) throw new IllegalArgumentException("Invalid party marker");
        }
    }

    public static final Type<PartyPositions> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cosmicminimap","party"));
    @Override public Type<PartyPositions> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf,PartyPositions> CODEC = new StreamCodec<>() {
        @Override public void encode(RegistryFriendlyByteBuf b, PartyPositions packet) {
            b.writeVarLong(packet.runId);
            b.writeUtf(packet.dimension, 256);
            b.writeByte(packet.dots.size());
            for (var dot : packet.dots) {
                b.writeUUID(dot.id); b.writeBoolean(dot.mercenary);
                b.writeDouble(dot.x); b.writeDouble(dot.y); b.writeDouble(dot.z);
            }
        }
        @Override public PartyPositions decode(RegistryFriendlyByteBuf b) {
            long run = b.readVarLong();
            String dimension = b.readUtf(256);
            int size = b.readUnsignedByte();
            if (size > CAP) throw new io.netty.handler.codec.DecoderException("Party marker limit exceeded");
            var entries = new ArrayList<Dot>(size);
            for (int i=0;i<size;i++) entries.add(new Dot(b.readUUID(),b.readBoolean(),b.readDouble(),b.readDouble(),b.readDouble()));
            return new PartyPositions(run, dimension, entries);
        }
    };

    static List<Dot> snapshot(ServerPlayer viewer, MapContext context, DungeonRunRegistryData.RunRecord run) {
        return snapshot(viewer, context, run, viewer.level().getServer().getPlayerList()::getPlayer, viewer.level()::getEntity);
    }

    static List<Dot> snapshot(ServerPlayer viewer, MapContext context, DungeonRunRegistryData.RunRecord run,
                              java.util.function.Function<UUID,ServerPlayer> players,
                              java.util.function.Function<UUID,Entity> entities) {
        var level = viewer.level();
        if (run == null || run.runId() != context.runId() || run.stateEnum() != DungeonRunState.ACTIVE
                || !run.containsDimension(level.dimension()) || !level.dimension().location().toString().equals(context.dimensionId())
                || !run.containsPlayer(viewer.getUUID()) || run.isCompletionExited(viewer.getUUID())) return List.of();
        var entries = new ArrayList<Dot>(CAP);
        var seen = new HashSet<UUID>();
        seen.add(viewer.getUUID());
        for (var id : run.orderedPlayers()) {
            if (entries.size() >= CAP || !seen.add(id) || run.isCompletionExited(id)) continue;
            var player = players.apply(id);
            if (player != null && player.level() == level && player.isAlive() && !player.isSpectator()
                    && !player.hasDisconnected()) entries.add(Dot.of(player));
        }
        for (var hire : run.mercenaries()) {
            if (entries.size() >= CAP || !seen.add(hire.id())) continue;
            if (entities.apply(hire.id()) instanceof MercenaryEntity entity && entity.level() == level && entity.isAlive() && entity.rest() == null
                    && entity.runId() == run.runId() && hire.equals(entity.contract())
                    && MercenaryLifecycle.admitted(run, hire, entity.getUUID(), context.dimensionId())) entries.add(Dot.of(entity));
        }
        return entries;
    }

    static void send(ServerPlayer viewer, MapContext context) {
        var run = DungeonRunRegistryData.get(viewer.level().getServer()).getRun(context.runId()).orElse(null);
        PacketDistributor.sendToPlayer(viewer, new PartyPositions(context.runId(),context.dimensionId(),snapshot(viewer,context,run)));
    }
}
