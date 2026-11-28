package net.goui.cosmicdungeon.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent only to the player whose first Tamsin agreement was committed. */
public record QuestAcceptedPayload(int containerId) implements CustomPacketPayload {
    public static final Type<QuestAcceptedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "quest_accepted"));
    public static final StreamCodec<ByteBuf, QuestAcceptedPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(QuestAcceptedPayload::new, QuestAcceptedPayload::containerId);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
