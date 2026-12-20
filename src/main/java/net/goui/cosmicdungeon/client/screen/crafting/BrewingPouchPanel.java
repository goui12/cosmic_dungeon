package net.goui.cosmicdungeon.client.screen.crafting;

import java.util.List;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;
import net.goui.cosmicdungeon.inventory.BrewingPouchSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** Render above the recipe rows. Item transfers always use the menu's actual slot index. */
final class BrewingPouchPanel {
    private record Cell(BrewingPouchSlot slot, ItemStack ghost) {}
    private final List<Cell> cells;
    private final String title;
    private int row;

    BrewingPouchPanel(AbstractContainerMenu menu, String role) {
        title = BrewingPouchSlot.title(role);
        cells = menu.slots.stream().filter(BrewingPouchSlot.class::isInstance).map(BrewingPouchSlot.class::cast)
                .filter(BrewingPouchSlot::isActive).map(slot -> new Cell(slot, slot.silhouette())).toList();
    }

    private static int columns(Rect p) { return Math.max(1, (p.width() - 12) / 18); }
    private int last(Rect p) { return Math.max(0, Math.ceilDiv(cells.size(), columns(p)) - 2); }
    boolean contains(Rect p, double x, double y) {
        return p.contains(x, y) && y >= p.y() + 40 && y < p.y() + 92;
    }
    void scroll(Rect p, int delta) { row = Math.clamp(row + delta, 0, last(p)); }
    private static Rect box(Rect p, int i) {
        return new Rect(p.x() + 4 + i % columns(p) * 18, p.y() + 53 + i / columns(p) * 18, 18, 18);
    }
    private static Rect arrow(Rect p, boolean down) {
        return new Rect(p.right() - 9, p.y() + (down ? 71 : 53), 8, 18);
    }
    BrewingPouchSlot press(Rect p, double x, double y) {
        if (last(p) > 0) for (boolean down : new boolean[]{false, true}) {
            if (arrow(p, down).contains(x, y)) {
                scroll(p, down ? 1 : -1);
                return null;
            }
        }
        int start = row * columns(p);
        for (int i = 0; i < 2 * columns(p) && start + i < cells.size(); i++)
            if (box(p, i).contains(x, y)) return cells.get(start + i).slot();
        return null;
    }

    void draw(GuiGraphics g, Rect p, int mx, int my) {
        if (p.width() < 25) return;
        var mc = Minecraft.getInstance();
        var font = mc.font;
        scroll(p, 0);
        int start = row * columns(p);
        float scale = Math.min(.86f, (p.width() - 7f) / font.width(title));
        PotionPaletteComponent.label(g, font, title, p.x() + 4, p.y() + 42, p.width() - 6, scale, 0xFFFFDF93);
        if (contains(p, mx, my) && my < p.y() + 52)
            g.setTooltipForNextFrame(font, Component.literal(title + " • Shift-click ingredients to store them"), mx, my);
        for (int i = 0; i < 2 * columns(p) && start + i < cells.size(); i++) {
            var box = box(p, i);
            var cell = cells.get(start + i);
            boolean hover = box.contains(mx, my);
            boolean empty = !cell.slot.hasItem();
            var icon = empty ? cell.ghost : cell.slot.getItem();
            int x = box.x() + 1, y = box.y() + 1;
            PotionPaletteComponent.bevel(g, box, hover ? 0xFF3C5369 : 0xFF1C2836, 0xFF62788C, 0xFF0C131E);
            g.renderItem(icon, x, y);
            if (empty) g.fill(x, y, x + 16, y + 16, hover ? 0x783C5369 : 0xAC1C2836);
            else g.renderItemDecorations(font, icon, x, y);
            if (hover) g.setTooltipForNextFrame(font, Screen.getTooltipFromItem(mc, icon), icon.getTooltipImage(), icon, mx, my);
        }
        if (last(p) > 0) {
            for (int d = 0; d <= 1; d++) {
                var button = arrow(p, d == 1);
                boolean active = d == 0 ? row > 0 : row < last(p);
                int color = !active ? 0xFF46596A : button.contains(mx, my) ? 0xFFFFDC7A : 0xFFC2D8EB;
                for (int i = 0; i < 3; i++) {
                    int y = button.y() + (d == 0 ? 7 + i : 10 - i);
                    g.fill(button.x() + 3 - i, y, button.x() + 4 + i, y + 1, color);
                }
            }
        }
    }
}
