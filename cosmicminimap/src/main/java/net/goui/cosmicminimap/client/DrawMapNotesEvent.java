package net.goui.cosmicminimap.client;

import net.goui.cosmicminimap.MapContext;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.bus.api.Event;

/** The geometry and note layers share this viewport, projection, and active scissor. */
public final class DrawMapNotesEvent extends Event {
    private final GuiGraphics graphics;
    private final MapProjection projection;
    private final MapContext context;
    private final boolean fullscreen;
    DrawMapNotesEvent(GuiGraphics graphics,MapProjection projection,MapContext context,boolean fullscreen) {
        this.graphics=graphics; this.projection=projection; this.context=context; this.fullscreen=fullscreen;
    }
    public int projectX(double x) { return projection.px(x); }
    public int projectY(double z,double feetY) { return projection.py(z, feetY); }
    public GuiGraphics graphics() { return graphics; }
    public MapContext context() { return context; }
    public boolean fullscreen() { return fullscreen; }
    public boolean round() { return projection.round; }
    public boolean contains(int sx,int sy) { return projection.contains(sx,sy); }
    public int minChunkX() { return projection.minChunkX(); }
    public int maxChunkX() { return projection.maxChunkX(); }
    public int minChunkZ(int floor) { return projection.minChunkZ(floor); }
    public int maxChunkZ(int floor) { return projection.maxChunkZ(floor); }
    public int x() { return projection.x; }
    public int y() { return projection.y; }
    public int width() { return projection.width; }
    public int height() { return projection.height; }
}
