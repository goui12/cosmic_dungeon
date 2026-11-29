package net.goui.cosmicdungeon.client.screen;

import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;

/** Optional client layout hooks. All input and render hitboxes share the resulting bounds. */
public final class HudPanelPlacement {
    public interface Layout {
        Rect group(int width, int height, Rect base);
        Rect skills(int width, int height, Rect base, Rect palette);
    }
    private static Layout layout;
    private HudPanelPlacement() {}
    public static void install(Layout value) { layout = value; }
    public static Rect group(int width, int height, Rect base) {
        return layout == null ? base : layout.group(width, height, base);
    }
    public static Rect skills(int width, int height, Rect base, Rect palette) {
        return layout == null ? base : layout.skills(width, height, base, palette);
    }
}
