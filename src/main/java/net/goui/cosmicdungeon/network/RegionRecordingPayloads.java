package net.goui.cosmicdungeon.network;

import java.util.UUID;
import net.goui.cosmicdungeon.region.RegionBounds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class RegionRecordingPayloads {
    private RegionRecordingPayloads() {}

    public record Access(UUID session, ResourceLocation dimension) implements CustomPacketPayload {
        public static final UUID DISABLED = new UUID(0, 0);
        public static final Type<Access> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "region_access"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Access> CODEC = StreamCodec.of(
                (b, p) -> { b.writeUUID(p.session); b.writeResourceLocation(p.dimension); },
                b -> new Access(b.readUUID(), b.readResourceLocation()));
        @Override public Type<Access> type() { return TYPE; }
    }

    public record Submit(UUID session, ResourceLocation dimension, String name, RegionBounds box) implements CustomPacketPayload {
        public static final Type<Submit> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "region_record"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Submit> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.session); b.writeResourceLocation(p.dimension); b.writeUtf(p.name, 64);
                    b.writeBlockPos(p.box.min()); b.writeBlockPos(p.box.max());
                }, b -> new Submit(b.readUUID(), b.readResourceLocation(), b.readUtf(64), new RegionBounds(b.readBlockPos(), b.readBlockPos())));
        @Override public Type<Submit> type() { return TYPE; }
    }
}
