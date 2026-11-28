package net.goui.cosmicdungeon.network;

import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The server grants a transient, dimension-specific authoring view to an individual client. */
public record DeveloperViewPayload(ResourceLocation dimension, int radius, Optional<BlockPos> marker)
        implements CustomPacketPayload {
    public static final int MAX_RADIUS = 16;
    public static final Type<DeveloperViewPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "developer_view"));
    public static final StreamCodec<ByteBuf, DeveloperViewPayload> CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, DeveloperViewPayload::dimension,
            ByteBufCodecs.VAR_INT, DeveloperViewPayload::radius,
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), DeveloperViewPayload::marker,
            DeveloperViewPayload::new);

    public DeveloperViewPayload {
        if (radius < 0 || radius > MAX_RADIUS) throw new IllegalArgumentException("Invalid X-ray radius: " + radius);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
