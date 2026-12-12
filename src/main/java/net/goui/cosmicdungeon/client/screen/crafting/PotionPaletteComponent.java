package net.goui.cosmicdungeon.client.screen.crafting;

import java.util.*;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;
import net.goui.cosmicdungeon.network.PotionCraftPayloads.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;

public final class PotionPaletteComponent {
    private static final ResourceLocation STONE = resource("textures/gui/skill_stonework.png");
    private static final ResourceLocation STAR = resource("container/potions/star");
    private static final ResourceLocation GOLD_STAR = resource("container/potions/star_selected");
    private static final ResourceLocation FUEL_GHOST = ResourceLocation.withDefaultNamespace("container/slot/brewing_fuel");
    private static final Map<String, ItemStack> MATERIALS = new HashMap<>();
    private PotionPaletteComponent() {}

    private static ResourceLocation resource(String path) { return ResourceLocation.fromNamespaceAndPath("cosmicdungeon", path); }
    static void clearCache() { MATERIALS.clear(); }

    private static ItemStack material(String key) {
        return MATERIALS.computeIfAbsent(key, id -> {
            var parts = id.split("/");
            var holder = BuiltInRegistries.ITEM.get(ResourceLocation.parse(parts[1]));
            if (holder.isEmpty()) return ItemStack.EMPTY;
            var item = holder.orElseThrow().value();
            if (parts[0].equals("item")) return new ItemStack(item);
            return BuiltInRegistries.POTION.get(ResourceLocation.parse(parts[2]))
                    .map(potion -> PotionContents.createItemStack(item, potion)).orElse(ItemStack.EMPTY);
        });
    }
    private static void fill(GuiGraphics g, Rect rect, int color) {
        if (rect.width() > 0 && rect.height() > 0) g.fill(rect.x(), rect.y(), rect.right(), rect.bottom(), color);
    }
    private static void bevel(GuiGraphics g, Rect r, int face, int top, int bottom) {
        if (r.width() < 2 || r.height() < 2) return;
        fill(g, r, bottom);
        g.fill(r.x(), r.y(), r.right() - 1, r.bottom() - 1, top);
        g.fill(r.x() + 1, r.y() + 1, r.right() - 1, r.bottom() - 1, face);
    }
    private static void add(List<Component> lines, String text, ChatFormatting color) {
        var mc = Minecraft.getInstance();
        int width = Math.max(1, Math.min(260, mc.getWindow().getGuiScaledWidth() - 16));
        for (String line : PotionPaletteModel.wrap(text, width, mc.font::width))
            lines.add(Component.literal(line).withStyle(color));
    }
    private static List<Component> outputTooltip(Entry entry) {
        var lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), entry.output()));
        if (entry.targetId().equals(net.goui.cosmicdungeon.potion.ModPotions.THROWABLE_HARM_ID))
            add(lines, "Direct hit only. Twice the base power of Splash Harming. Heals undead.", ChatFormatting.GOLD);
        if (entry.targetId().matches("minecraft:(long_|strong_)?poison_splash"))
            add(lines, "Hits visible enemies within 8 blocks of impact.", ChatFormatting.GOLD);
        return lines;
    }
    public static List<Component> details(Entry entry, boolean pending) {
        var lines = outputTooltip(entry);
        add(lines, PotionPaletteModel.source(entry), ChatFormatting.GRAY);
        add(lines, "Craftable from your inventory: " + entry.own() + ". With the group: " + entry.shared() + ".", ChatFormatting.GRAY);
        for (var cost : entry.materials()) {
            var stack = material(cost.key());
            String name = stack.isEmpty() ? cost.key() : stack.getHoverName().getString();
            add(lines, cost.needed() + " × " + name + "  •  Own " + cost.own() + " / with group " + cost.shared(), ChatFormatting.GRAY);
        }
        if (entry.steps() > 0)
            add(lines, "Brewing steps: " + entry.steps() + ". New fuel powder included: " + entry.powders() + ".", ChatFormatting.GRAY);
        add(lines, PotionPaletteModel.snapshotStatus(pending), ChatFormatting.GRAY);
        if (!pending && PotionPaletteModel.count(entry) > 0)
            add(lines, "Click to brew onto your cursor. Shift-click to brew into your inventory.", ChatFormatting.YELLOW);
        return lines;
    }
    private static void label(GuiGraphics g, Font font, String text, int x, int y, int width, float scale, int color) {
        if (width <= 0) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawString(font, font.plainSubstrByWidth(text, (int)(width / scale)), 0, 0, color, true);
        g.pose().popMatrix();
    }
    private static void panel(GuiGraphics g, Font font, PotionPaletteLayout layout, String role) {
        var p = layout.panel();
        bevel(g, p, 0xFF121C29, 0xFF687F96, 0xFF091019);
        g.blit(RenderPipelines.GUI_TEXTURED, STONE, p.x() + 1, p.y() + 1, 0, 0, Math.max(0, p.width() - 2), 16, 128, 16, 128, 128);
        String title = role.equals("theurgist") ? "Theurgist" : "Venefex";
        float scale = p.width() < 92 ? .7f : .9f;
        int classWidth = (int)Math.ceil(font.width(title) * scale);
        int cx = p.right() - classWidth - 4;
        label(g, font, "Potions", p.x() + 4, p.y() + 5, cx - p.x() - 6, scale, 0xFFFFDE83);
        label(g, font, title, cx, p.y() + 5, classWidth + 1, scale, 0xFFF8F6EE);
    }
    private static void fuel(GuiGraphics g, Font font, PotionPaletteLayout layout, PotionPaletteState state,
                             ItemStack stored, int mx, int my) {
        var bar = layout.fuel(); var slot = layout.fuelSlot();
        int charges = state.view().charges(), capacity = state.view().perPowder();
        String count = charges + "/" + capacity;
        int countW = (int)Math.ceil(font.width(count) * .8f);
        int cx = bar.right() - countW;
        label(g, font, bar.width() < 85 ? "Fuel" : "Brewing fuel", bar.x(), bar.y() - 10, cx - bar.x() - 2, .8f, 0xFFE7ECEF);
        label(g, font, count, cx, bar.y() - 10, countW + 1, .8f, 0xFFFFD668);
        bevel(g, bar, 0xFF0B1016, 0xFF72879A, 0xFF344558);
        int length = charges * Math.max(0, bar.width() - 2) / capacity;
        if (length > 0) g.fill(bar.x() + 1, bar.y() + 1, bar.x() + 1 + length, bar.bottom() - 1, 0xFFFFBF35);
        bevel(g, slot, 0xFF263441, 0xFF8092A5, 0xFF46596B);
        if (stored.isEmpty()) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, FUEL_GHOST, slot.x() + 1, slot.y() + 1, 16, 16);
        } else {
            g.renderItem(stored, slot.x() + 1, slot.y() + 1);
            g.renderItemDecorations(font, stored, slot.x() + 1, slot.y() + 1);
        }
        if (slot.contains(mx, my)) {
            var stack = stored.isEmpty() ? new ItemStack(Items.BLAZE_POWDER) : stored;
            var lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
            add(lines, "Blaze powder is automatically consumed when auto-brewing potions. Place a blaze rod here to make two blaze powder.", ChatFormatting.GRAY);
            g.setTooltipForNextFrame(font, lines, stack.getTooltipImage(), stack, mx, my);
        } else if (bar.contains(mx, my)) {
            g.setTooltipForNextFrame(font, Component.literal(charges + " of " + capacity + " fuel charges. Unused charges carry over."), mx, my);
        }
    }
    private static void ingredient(GuiGraphics g, Font font, Rect cell, ItemStack stack, int amount, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cell.x(), cell.y());
        g.pose().scale(.75f, .75f);
        g.renderItem(stack, 0, 0);
        g.pose().popMatrix();
        String count = Integer.toString(amount);
        int width = (int)Math.ceil(font.width(count) * .75f);
        label(g, font, count, cell.right() - width, cell.bottom() - 7, width + 1, .75f, color);
    }
    private static void card(GuiGraphics g, Font font, Rect box, Entry entry, PotionPaletteState state, int mx, int my) {
        var card = PotionPaletteLayout.card(box, entry.materials().size());
        var output = entry.output();
        boolean quoted = state.view().run() > 0;
        int rim = !quoted ? 0xFF738599 : entry.own() > 0 ? 0xFF9ABC8D : entry.shared() > 0 ? 0xFF86A9C8 : 0xFFF1ADB9;
        bevel(g, box, quoted ? PotionPaletteModel.background(entry) : 0xFF34404C, rim, 0xFF16202A);
        g.enableScissor(box.x(), box.y(), box.right(), box.bottom());
        var star = card.star(); boolean favorite = state.favorite(entry.targetId());
        g.blitSprite(RenderPipelines.GUI_TEXTURED, favorite || star.contains(mx, my) ? GOLD_STAR : STAR,
                star.x() + 1, star.y() + 1, 11, 11);
        g.renderItem(output, card.output().x(), card.output().y());
        String total = Integer.toString(PotionPaletteModel.count(entry));
        if (quoted) g.drawString(font, total, box.right() - font.width(total) - 3, box.y() + 3, PotionPaletteModel.color(entry), true);
        var name = card.name();
        if (name.width() > 0) {
            g.pose().pushMatrix();
            g.pose().translate(name.x(), name.y());
            g.pose().scale(.85f, .85f);
            var lines = font.split(output.getHoverName(), Math.max(1, (int)(name.width() / .85f)));
            for (int i = 0; i < Math.min(2, lines.size()); i++)
                g.drawString(font, lines.get(i), 0, i * font.lineHeight, 0xFFFFFCF4, true);
            g.pose().popMatrix();
        }
        var variant = card.variant();
        label(g, font, PotionPaletteModel.variantLabel(entry), variant.x(), variant.y(), variant.width(), .8f, 0xFFE0E8DF);
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < entry.materials().size(); i++) {
            var cost = entry.materials().get(i); var cell = card.materials().get(i);
            var stack = material(cost.key());
            ingredient(g, font, cell, stack, cost.needed(), PotionPaletteModel.materialColor(cost));
            if (cell.contains(mx, my)) hovered = stack;
        }
        g.disableScissor();
        if (!box.contains(mx, my)) return;
        if (!hovered.isEmpty()) {
            g.setTooltipForNextFrame(font, hovered, mx, my);
        } else if (star.contains(mx, my)) {
            g.setTooltipForNextFrame(font, Component.literal(favorite ? "Remove from favorites" : "Add to favorites"), mx, my);
        } else if (card.output().contains(mx, my) || name.contains(mx, my)) {
            g.setTooltipForNextFrame(font, outputTooltip(entry), output.getTooltipImage(), output, mx, my);
        } else {
            var tooltip = quoted ? details(entry, state.pending())
                    : outputTooltip(entry);
            if (!quoted) add(tooltip, "Crafting availability is shown in an active dungeon.", ChatFormatting.GRAY);
            g.setTooltipForNextFrame(font, tooltip, output.getTooltipImage(), output, mx, my);
        }
    }
    public static void draw(GuiGraphics g, PotionPaletteLayout layout, PotionPaletteState state, String role,
                            ItemStack stored, int mouseX, int mouseY) {
        if (layout.panel().width() < 2) return;
        var font = Minecraft.getInstance().font;
        g.nextStratum();
        panel(g, font, layout, role);
        fuel(g, font, layout, state, stored, mouseX, mouseY);
        var entries = state.entries();
        for (int i = 0; i < layout.tiles().size(); i++)
            card(g, font, layout.tiles().get(i), entries.get(layout.first() + i), state, mouseX, mouseY);
        if (layout.maxFirst() > 0) {
            fill(g, layout.track(), 0xFF0A1019);
            bevel(g, layout.thumb(), 0xFF889CAC, 0xFFB1C5CF, 0xFF425261);
        }
    }
}
