package net.goui.cosmicminimap.client;

import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.bus.api.Event;

/** Posted once for a visible map. Geometry and note renderers share the same viewport. */
public final class MapRenderEvent extends Event {
    private final GuiGraphics graphics;
    private final MapViewport viewport;
    private final boolean fullscreen;
    MapRenderEvent(GuiGraphics graphics, MapViewport viewport, boolean fullscreen) {
        this.graphics = graphics;
        this.viewport = viewport;
        this.fullscreen = fullscreen;
    }
    public GuiGraphics graphics() { return graphics; }
    public int x() { return viewport.x(); }
    public int y() { return viewport.y(); }
    public int width() { return viewport.width(); }
    public int height() { return viewport.height(); }
    public boolean round() { return viewport.round(); }
    public boolean fullscreen() { return fullscreen; }
}
