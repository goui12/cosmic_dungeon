package net.goui.cosmicminimap;

import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Full context on every transition so that rejoins and dimension changes recover independently. */
public record MapSessionPayload(Optional<MapContext> context, Action action) implements CustomPacketPayload {
    public enum Action { SYNC, ENTRY, TOGGLE, RESPAWN }
    public static final Type<MapSessionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cosmicminimap", "session"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MapSessionPayload> CODEC = new StreamCodec<>() {
        public void encode(RegistryFriendlyByteBuf buf, MapSessionPayload packet) {
            buf.writeEnum(packet.action);
            buf.writeBoolean(packet.context.isPresent());
            packet.context.ifPresent(c -> {
                buf.writeVarLong(c.runId());
                buf.writeUtf(c.dungeonId(), 128);
                buf.writeUtf(c.dimensionId(), 256);
                buf.writeUtf(c.templateDimensionId(), 256);
            });
        }
        public MapSessionPayload decode(RegistryFriendlyByteBuf buf) {
            Action action = buf.readEnum(Action.class);
            return new MapSessionPayload(buf.readBoolean()
                    ? Optional.of(new MapContext(buf.readVarLong(), buf.readUtf(128), buf.readUtf(256), buf.readUtf(256)))
                    : Optional.empty(), action);
        }
    };
    @Override public Type<MapSessionPayload> type() { return TYPE; }
}
