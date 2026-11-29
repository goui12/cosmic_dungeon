package net.goui.cosmicminimap.notes;

import io.netty.buffer.ByteBuf;
import net.goui.cosmicminimap.MapContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

/** Reliable ordered deltas, scoped to one run and physical dimension. Absent text removes a marker. */
record NoteUpdate(long run, String dimension, List<Change> changes) implements CustomPacketPayload {
    static final int MAX_CHANGES = 16;
    static final Type<NoteUpdate> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cosmicminimap", "note"));

    record Change(String name, BlockPos pos, Optional<String> text) {
        static final StreamCodec<ByteBuf, Change> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Change::name,
                BlockPos.STREAM_CODEC, Change::pos,
                ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), Change::text, Change::new);

        static Change from(MapNote note, boolean deleted) {
            return new Change(note.name(), note.pos(), deleted ? Optional.empty() : Optional.of(note.text()));
        }
    }

    static final StreamCodec<ByteBuf, NoteUpdate> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, NoteUpdate::run,
            ByteBufCodecs.STRING_UTF8, NoteUpdate::dimension,
            Change.CODEC.apply(ByteBufCodecs.list(MAX_CHANGES)), NoteUpdate::changes, NoteUpdate::new);

    boolean matches(MapContext context) {
        return run == context.runId() && dimension.equals(context.dimensionId());
    }

    @Override
    public Type<NoteUpdate> type() {
        return TYPE;
    }
}
