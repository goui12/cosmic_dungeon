package net.goui.cosmicdungeon.client.screen.crafting;

import java.util.*;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;

/** The painting and hit tests use the same scaled-screen rectangles. */
public record PotionPaletteLayout(Rect panel, Rect fuel, Rect fuelSlot, List<Rect> tiles, Rect track, Rect thumb,
                                 int first, int maxFirst, int rowHeight) {
    private static final int HEADER = 43, CELL = 14;
    public PotionPaletteLayout { tiles = List.copyOf(tiles); }
    public static PotionPaletteLayout of(int width, int height, int left, int top, int inventoryWidth, int count) {
        return of(width, height, left, top, inventoryWidth, count, 0);
    }
    public static PotionPaletteLayout of(int width, int height, int left, int top, int inventoryWidth, int count, int offset) {
        return of(width, height, left, top, inventoryWidth, count, offset, 0);
    }
    public static PotionPaletteLayout of(int width, int height, int left, int top, int inventoryWidth,
                                        int count, int offset, int maxMaterials) {
        return of(width, height, left, top, inventoryWidth, count, offset, maxMaterials, false);
    }
    public static PotionPaletteLayout of(int width, int height, int left, int top, int inventoryWidth,
                                        int count, int offset, int maxMaterials, boolean withPouch) {
        int header = HEADER + (withPouch ? 50 : 0);
        int sw = Math.max(1, width), sh = Math.max(1, height);
        int x = Math.clamp(left + inventoryWidth + 3, 0, sw);
        int w = Math.min(212, Math.max(0, sw - x - 3));
        int h = Math.max(0, Math.min(sh - 4, 290));
        int y = Math.clamp(top, 0, Math.max(0, sh - h - 2));
        int tileWidth = Math.max(0, w - 12);
        int ingredientRows = Math.ceilDiv(maxMaterials, columns(tileWidth));
        int row = nameBottom(tileWidth) + 5 + Math.max(11, ingredientRows * CELL + (inline(tileWidth) ? 0 : 10));
        int capacity = Math.max(0, (h - header - 3) / row);
        int shown = Math.min(Math.max(0, count), capacity);
        int max = Math.max(0, count - shown), first = Math.clamp(offset, 0, max);
        var rows = new ArrayList<Rect>();
        for (int i = 0; i < shown; i++) rows.add(new Rect(x + 3, y + header + i * row, tileWidth, row - 2));
        var track = new Rect(x + Math.max(0, w - 7), y + header, Math.min(4, w), Math.max(0, shown * row - 2));
        int thumbH = max == 0 ? track.height() : Math.min(track.height(), Math.max(10, track.height() * shown / Math.max(1, count)));
        int travel = track.height() - thumbH;
        var thumb = new Rect(track.x(), track.y() + (max == 0 ? 0 : first * travel / max), track.width(), thumbH);
        int side = Math.min(18, Math.max(0, w - 7));
        var slot = new Rect(x + Math.max(0, w - side - 4), y + 20, side, side);
        var meter = new Rect(x + 4, y + 33, Math.max(0, slot.x() - x - 7), 4);
        return new PotionPaletteLayout(new Rect(x, y, w, h), meter, slot, rows, track, thumb, first, max, row);
    }
    private static boolean inline(int width) { return width >= 146; }
    private static int columns(int width) { return Math.max(1, (width - (inline(width) ? 64 : 4)) / CELL); }
    private static int nameBottom(int width) { return width < 112 ? 39 : 22; }

    public record Card(Rect star, Rect output, Rect name, Rect variant, List<Rect> materials) {}

    public static Card card(Rect tile, int count) {
        int x = tile.x(), y = tile.y(), width = tile.width();
        var star = new Rect(x + 2, y + 3, 13, 14);
        var output = new Rect(star.right(), y + 2, 16, 16);
        boolean narrow = width < 112;
        int nx = narrow ? x + 3 : output.right() + 2;
        var name = new Rect(nx, narrow ? y + 19 : y + 3, Math.max(0, tile.right() - nx - (narrow ? 3 : 20)), 18);
        int perLine = columns(width);
        var icons = new ArrayList<Rect>(count);
        for (int i = 0; i < count; i++) {
            int fromEnd = count - 1 - i;
            int right = tile.right() - 2 - fromEnd % perLine * CELL;
            int bottom = tile.bottom() - 2 - fromEnd / perLine * CELL;
            icons.add(new Rect(right - CELL, bottom - CELL, CELL, CELL));
        }
        int iconLines = Math.ceilDiv(count, perLine);
        int vy = tile.bottom() - 11 - (inline(width) ? 0 : iconLines * CELL);
        int vw = inline(width) && !icons.isEmpty() ? tile.width() - 6 - Math.min(count, perLine) * CELL : tile.width() - 6;
        return new Card(star, output, name, new Rect(x + 3, vy, Math.max(0, vw), 9), List.copyOf(icons));
    }

    public int indexAt(double x, double y) {
        for (int i = 0; i < tiles.size(); i++) if (tiles.get(i).contains(x, y)) return first + i;
        return -1;
    }
    public int offsetAt(double mouseY, double grab) {
        int travel = track.height() - thumb.height();
        return travel <= 0 ? 0 : Math.clamp((int)Math.round((mouseY - track.y() - grab) * maxFirst / travel), 0, maxFirst);
    }
}
