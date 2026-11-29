package net.goui.cosmicminimap.discovery;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = "cosmicminimap")
public record MapGeometryPacket(long runId, String dimension, boolean reset, long[] cells, byte[] flags)
        implements CustomPacketPayload {
    public static final int LIMIT = 256;
    public static final Type<MapGeometryPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("cosmicminimap", "geometry"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MapGeometryPacket> CODEC = new StreamCodec<>() {
        @Override public void encode(RegistryFriendlyByteBuf buf, MapGeometryPacket packet) {
            buf.writeVarLong(packet.runId);
            buf.writeUtf(packet.dimension, 256);
            buf.writeBoolean(packet.reset);
            buf.writeVarInt(packet.cells.length);
            for (int i = 0; i < packet.cells.length; i++) {
                buf.writeLong(packet.cells[i]);
                buf.writeByte(packet.flags[i]);
            }
        }
        @Override public MapGeometryPacket decode(RegistryFriendlyByteBuf buf) {
            long run = buf.readVarLong();
            String dimension = buf.readUtf(256);
            boolean reset = buf.readBoolean();
            int size = buf.readVarInt();
            if (size < 0 || size > LIMIT) throw new IllegalArgumentException("Invalid map page size");
            long[] cells = new long[size];
            byte[] flags = new byte[size];
            for (int i = 0; i < size; i++) {
                cells[i] = buf.readLong();
                flags[i] = buf.readByte();
            }
            return new MapGeometryPacket(run, dimension, reset, cells, flags);
        }
    };

    public MapGeometryPacket {
        if (runId <= 0 || cells.length != flags.length || cells.length > LIMIT)
            throw new IllegalArgumentException("Invalid map page");
    }
    @Override public Type<MapGeometryPacket> type() { return TYPE; }

    @SubscribeEvent public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC);
    }
}
