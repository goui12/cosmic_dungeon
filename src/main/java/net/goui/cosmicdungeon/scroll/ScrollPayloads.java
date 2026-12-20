package net.goui.cosmicdungeon.scroll;

import java.util.UUID;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.network.ClientNetworkDispatch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ScrollPayloads {
    private ScrollPayloads() {}

    public record Open(UUID token, boolean editor, boolean disposable, String title, String text)
            implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                CosmicDungeonMod.MOD_ID, "scroll_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.token); b.writeBoolean(p.editor); b.writeBoolean(p.disposable);
                    b.writeUtf(p.title, ScrollContent.NAME_LIMIT); b.writeUtf(p.text, ScrollContent.TEXT_LIMIT);
                }, b -> new Open(b.readUUID(), b.readBoolean(), b.readBoolean(),
                        b.readUtf(ScrollContent.NAME_LIMIT), b.readUtf(ScrollContent.TEXT_LIMIT)));
        @Override public Type<Open> type() { return TYPE; }
    }

    /** Close carries no text or authority flags. The server retains the original hand and run. */
    public record Finish(UUID token, boolean save, String title, String text) implements CustomPacketPayload {
        public static final Type<Finish> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
                CosmicDungeonMod.MOD_ID, "scroll_finish"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Finish> CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeUUID(p.token); b.writeBoolean(p.save);
                    if (p.save) {
                        b.writeUtf(p.title, ScrollContent.NAME_LIMIT); b.writeUtf(p.text, ScrollContent.TEXT_LIMIT);
                    }
                }, b -> {
                    var token = b.readUUID();
                    return b.readBoolean() ? new Finish(token, true,
                            b.readUtf(ScrollContent.NAME_LIMIT), b.readUtf(ScrollContent.TEXT_LIMIT))
                            : new Finish(token, false, "", "");
                });
        @Override public Type<Finish> type() { return TYPE; }
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Open.TYPE, Open.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onScroll", payload)));
        registrar.playToServer(Finish.TYPE, Finish.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) ScrollItem.finish(player, payload);
        }));
    }
}
