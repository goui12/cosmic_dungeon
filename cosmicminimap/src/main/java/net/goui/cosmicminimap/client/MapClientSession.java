package net.goui.cosmicminimap.client;

import java.util.Optional;
import java.util.UUID;
import net.goui.cosmicminimap.MapContext;
import net.goui.cosmicminimap.MapSessionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = "cosmicminimap", value = Dist.CLIENT)
public final class MapClientSession {
    private static Optional<MapContext> context = Optional.empty();
    private static UUID profile;
    private static CornerVisibility visibility;
    private MapClientSession() {}

    /** Filters a stale physical dimension during client transfer even before the server reset arrives. */
    public static Optional<MapContext> current() {
        var level = Minecraft.getInstance().level;
        if (level == null) return Optional.empty();
        return context.filter(c -> c.dimensionId().equals(level.dimension().location().toString()));
    }

    private static CornerVisibility visibility() {
        UUID id = Minecraft.getInstance().getUser().getProfileId();
        if (!id.equals(profile)) {
            profile = id;
            visibility = new CornerVisibility(FMLPaths.CONFIGDIR.get().resolve("cosmicminimap/visibility").resolve(id + ".txt"));
        }
        return visibility;
    }
    public interface CornerPreferenceStore {
        boolean visible(boolean legacyPreference);
        void setVisible(boolean value);
    }
    private static CornerPreferenceStore settings;
    public static void installCornerPreferences(CornerPreferenceStore store) { settings = store; }
    public static boolean cornerPreference() {
        boolean previous = visibility().visible();
        return settings == null ? previous : settings.visible(previous);
    }
    public static void setCornerPreference(boolean enabled) {
        if (settings == null) visibility().set(enabled);
        else settings.setVisible(enabled);
    }

    private static void change(Optional<MapContext> next, boolean refresh) {
        if (!refresh && context.equals(next)) return;
        var previous = context;
        context = next;
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof FullMapScreen) mc.setScreen(null);
        NeoForge.EVENT_BUS.post(new MapClientContextEvent(previous, next));
    }

    static void receive(MapSessionPayload packet) {
        change(packet.context(), packet.action() == MapSessionPayload.Action.RESPAWN);
        if (packet.context().isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (packet.action() == MapSessionPayload.Action.ENTRY) {
            mc.gui.getChat().addMessage(Component.translatable("cosmicminimap.entry", MapClientControls.cornerLabel(),
                    MapClientControls.fullLabel()));
        } else if (packet.action() == MapSessionPayload.Action.TOGGLE && current().isPresent()) {
            setCornerPreference(!cornerPreference());
        }
    }
    static void toggleCorner() { if (current().isPresent()) setCornerPreference(!cornerPreference()); }
    static void toggleFull() {
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof FullMapScreen) mc.setScreen(null);
        else if (mc.screen == null && current().isPresent()) mc.setScreen(new FullMapScreen());
    }
    static boolean fullOpen() { return Minecraft.getInstance().screen instanceof FullMapScreen; }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { change(Optional.empty(), false); }

    @SubscribeEvent public static void hud(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null || current().isEmpty() || !cornerPreference()) return;
        var graphics = event.getGuiGraphics();
        render(graphics, MapViewport.hud(graphics.guiWidth(), graphics.guiHeight()), false);
    }
    private static void render(GuiGraphics graphics, MapViewport bounds, boolean full) {
        if (bounds.width() <= 0 || bounds.height() <= 0) return;
        graphics.enableScissor(bounds.x(), bounds.y(), bounds.x() + bounds.width(), bounds.y() + bounds.height());
        try { NeoForge.EVENT_BUS.post(new MapRenderEvent(graphics, bounds, full)); }
        finally { graphics.disableScissor(); }
    }

    private static final class FullMapScreen extends Screen {
        FullMapScreen() { super(Component.translatable("cosmicminimap.full")); }
        @Override public boolean isPauseScreen() { return false; }
        @Override public void renderBackground(GuiGraphics graphics, int x, int y, float partial) { }
        @Override public void render(GuiGraphics graphics, int x, int y, float partial) {
            if (current().isPresent()) MapClientSession.render(graphics, new MapViewport(0, 0, width, height, false), true);
            super.render(graphics, x, y, partial);
        }
    }
}
