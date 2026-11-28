package net.goui.cosmicdungeon.network;

import io.netty.buffer.ByteBuf;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Personal, read-only hint state. A negative count means this player already found a spectral Bloom. */
public record TutorialHintsPayload(long run, ResourceLocation dimension, int blooms, Optional<BlockPos> pad)
        implements CustomPacketPayload {
    public static final Type<TutorialHintsPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "tutorial_hints"));
    public static final StreamCodec<ByteBuf, TutorialHintsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, TutorialHintsPayload::run,
            ResourceLocation.STREAM_CODEC, TutorialHintsPayload::dimension,
            ByteBufCodecs.VAR_INT, TutorialHintsPayload::blooms,
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), TutorialHintsPayload::pad,
            TutorialHintsPayload::new);
    public static final TutorialHintsPayload EMPTY =
            new TutorialHintsPayload(0, ResourceLocation.withDefaultNamespace("overworld"), -1, Optional.empty());

    public TutorialHintsPayload {
        Objects.requireNonNull(dimension);
        Objects.requireNonNull(pad);
        if (run < 0 || blooms < -1 || blooms > 6 || run == 0 && (blooms != -1 || pad.isPresent())) {
            throw new IllegalArgumentException("Invalid tutorial hint state");
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
