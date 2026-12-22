package net.goui.cosmicdungeon.console.client;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import net.goui.cosmicdungeon.console.ConsoleWire;
import net.goui.cosmicdungeon.console.ConsoleWire.*;
import net.goui.cosmicdungeon.console.Feed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Core owns subscriptions and fallback. No add-on is needed to play. */
@EventBusSubscriber(modid="cosmicdungeon",value=Dist.CLIENT)
public final class ConsoleClient {
    private ConsoleClient(){}
    private static volatile ConsoleApiV1 provider;
    private static final NoticeDelivery notices = new NoticeDelivery(ConsoleClient::fallback);
    private static Feed.Mask mask = Feed.Mask.EMPTY;
    private static boolean connected, allowed, warned;
    private static long lastServerLine, localId;

    static synchronized void register(ConsoleApiV1 value) {
        if (provider != null) throw new IllegalStateException("Console provider already installed");
        provider = Objects.requireNonNull(value);
    }

    public static boolean available() { return provider != null; }
    public static void settings(Screen parent) { invoke(p -> p.settings(parent)); }
    public static void open() { invoke(ConsoleApiV1::open); }
    public static boolean showMobParticles() { return MobAuras.enabled(); }
    static void particles(boolean value) { MobAuras.set(value); }
    static boolean listening() { return allowed && available() && !mask.equals(Feed.Mask.EMPTY); }

    private static void invoke(Consumer<ConsoleApiV1> action) {
        if (provider == null) return;
        try { action.accept(provider); }
        catch (RuntimeException | LinkageError failure) { disable(failure); }
    }

    private static void disable(Throwable failure) {
        var previous = provider;
        provider = null;
        closed();
        try { if (previous != null) previous.stop(); }
        catch (RuntimeException | LinkageError shutdown) { failure.addSuppressed(shutdown); }
        com.mojang.logging.LogUtils.getLogger().warn("Disabled failed console provider", failure);
        warn("Cosmic Console unavailable. Standard notices restored.");
    }

    private static boolean offer(Line line) {
        if (provider == null) return false;
        try { return provider.offer(line); }
        catch (RuntimeException | LinkageError failure) { disable(failure); return false; }
    }

    private static void request() {
        if (connected && Minecraft.getInstance().getConnection() != null)
            ClientPacketDistributor.sendToServer(new Select(mask));
    }

    static void select(Feed.Mask selection) {
        if (provider == null && !selection.equals(Feed.Mask.EMPTY)) return;
        if (mask.equals(selection)) return;
        warned = false;
        mask = selection;
        if (mask.equals(Feed.Mask.EMPTY)) { allowed = false; ViewEvents.clear(); }
        request();
    }

    static void closed() {
        select(Feed.Mask.EMPTY);
        notices.restore();
    }

    static void acknowledge(long sequence, boolean accepted) { notices.acknowledge(sequence, accepted); }

    private static void warn(String message) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.literal(message), false);
    }

    private static void busy() {
        if (available() && !warned) {
            warned = true;
            warn("Console backlog. Some events were missed.");
        }
    }

    private static void fallback(Line line) {
        var player = Minecraft.getInstance().player;
        if (player != null) line.original().ifPresent(c -> player.displayClientMessage(c, line.overlay()));
    }

    private static void receive(Lines packet) {
        if (!connected) return;
        if (allowed && !packet.allowed()) {
            invoke(ConsoleApiV1::clear);
            ViewEvents.clear();
            notices.restore();
        }
        allowed = packet.allowed() && !mask.equals(Feed.Mask.EMPTY);
        for (Line line : packet.lines()) {
            if (line.sequence() <= lastServerLine) continue;
            lastServerLine = line.sequence();
            boolean selected = listening() && mask.matches(line.mask());
            if (!notices.deliver(line, selected ? ConsoleClient::offer : null) && selected) busy();
        }
    }

    static void local(String text, Feed... flags) {
        if (!listening()) return;
        Feed.Mask tags = Feed.Mask.of(flags);
        if (mask.matches(tags) && !offer(new Line(tags, --localId-10, System.currentTimeMillis(),
                text, Optional.empty(), false))) busy();
    }

    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOWEST)
    public static void boss(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (listening() && mask.matches(Feed.Mask.of(Feed.BOSS))) ViewEvents.visibleBoss(event.getBossEvent());
    }
    @SubscribeEvent public static void join(ClientPlayerNetworkEvent.LoggingIn event) {
        ConsoleWire.receiver = ConsoleClient::receive;
        connected = true;
        lastServerLine = 0;
        allowed = false;
        if (!mask.equals(Feed.Mask.EMPTY)) request();
    }
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut event) {
        connected = false;
        allowed = false;
        notices.disconnect();
        ViewEvents.clear();
        invoke(ConsoleApiV1::clear);
    }
}
