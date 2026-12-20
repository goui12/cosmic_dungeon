package net.goui.cosmicdungeon.scroll.client;

import net.goui.cosmicdungeon.network.ModNetwork;
import net.goui.cosmicdungeon.scroll.ScrollContent;
import net.goui.cosmicdungeon.scroll.ScrollPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.FittingMultiLineTextWidget;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;

/** Only an explicit Done, Esc or Save sends a finish packet. Screen replacement and disconnect do not. */
public final class ScrollScreen extends Screen {
    private final ScrollPayloads.Open page;
    private final ClientPacketListener connection;
    private EditBox name;
    private MultiLineEditBox editor;
    private FittingMultiLineTextWidget reader;
    private int x, y, w, h;
    private boolean submitted;

    private ScrollScreen(ScrollPayloads.Open page, ClientPacketListener connection) {
        super(Component.literal(page.title().isBlank() ? "Scroll" : page.title()));
        this.page = page;
        this.connection = connection;
    }

    public static void open(ScrollPayloads.Open page) {
        var client = Minecraft.getInstance();
        if (client.getConnection() == null || client.player == null || !client.player.isAlive()
                || (client.screen != null && !(client.screen instanceof ScrollScreen))) return;
        client.setScreen(new ScrollScreen(page, client.getConnection()));
    }

    @Override protected void init() {
        w = Math.min(400, width - 28);
        h = Math.min(420, height - 20);
        x = (width - w) / 2;
        y = (height - h) / 2;
        int left = x + 12, top = y + 40, bodyWidth = w - 28, bodyHeight = h - 92;
        int bottom = y + h - 29;
        if (page.editor()) {
            String previousName = name == null ? page.title() : name.getValue();
            String previousText = editor == null ? page.text() : editor.getValue();
            double scroll = editor == null ? 0 : editor.scrollAmount();
            name = addRenderableWidget(new EditBox(font, left + 36, y + 10, bodyWidth - 36, 20, Component.literal("Scroll name")));
            name.setMaxLength(ScrollContent.NAME_LIMIT);
            name.setHint(Component.literal("Scroll"));
            name.setValue(previousName);
            editor = addRenderableWidget(MultiLineEditBox.builder().setX(left).setY(top)
                    .setPlaceholder(Component.literal("Write on this Scroll…"))
                    .setTextColor(0xfff6e7c6).setTextShadow(false).setShowDecorations(false)
                    .build(font, bodyWidth, bodyHeight, Component.literal("Scroll text")));
            editor.setCharacterLimit(ScrollContent.TEXT_LIMIT);
            editor.setValue(previousText);
            editor.setScrollAmount(scroll);
            addRenderableWidget(Button.builder(Component.literal("Save"), b -> finish(true))
                    .bounds(width / 2 - 88, bottom, 84, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                    .bounds(width / 2 + 4, bottom, 84, 20).build());
            setInitialFocus(editor);
        } else {
            double scroll = reader == null ? 0 : reader.scrollAmount();
            reader = addRenderableWidget(new FittingMultiLineTextWidget(left, top, bodyWidth, bodyHeight,
                    Component.literal(page.text()), font).setColor(0xfff6e7c6));
            reader.setScrollAmount(scroll);
            addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                    .bounds(width / 2 - 48, bottom, 96, 20).build());
        }
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partialTick) {
        g.fill(x + 3, y + 4, x + w + 3, y + h + 4, 0x80251a11);
        g.fill(x, y, x + w, y + h, 0xffd9b87f);
        g.fill(x + 4, y + 4, x + w - 4, y + h - 4, 0xffefd9ad);
        for (int edge : new int[]{y, y + h - 4}) {
            g.fill(x - 4, edge, x + w + 4, edge + 4, 0xff774827);
            g.fill(x - 3, edge, x + w + 3, edge + 1, 0xffc88e4d);
        }
        g.fill(x + 10, y + 38, x + w - 8, y + h - 50, 0xff24201b);
        if (page.editor()) {
            g.drawString(font, "Name", x + 13, y + 16, 0xff513521, false);
            g.drawCenteredString(font, editor.getValue().length() + " / " + ScrollContent.TEXT_LIMIT,
                    width / 2, y + h - 44, 0xff654225);
        } else {
            String heading = font.plainSubstrByWidth(title.getString(), w - 22);
            g.drawString(font, heading, (width - font.width(heading)) / 2, y + 16, 0xff4b2c15, false);
            if (heading.length() < title.getString().length() && my > y + 5 && my < y + 33)
                g.setTooltipForNextFrame(font, title, mx, my);
            if (page.disposable()) {
                String warning = "This Scroll disappears when you close it.";
                g.drawString(font, warning, (width - font.width(warning)) / 2, y + h - 44, 0xff8c2818, false);
            }
        }
        super.render(g, mx, my, partialTick);
    }

    private void finish(boolean save) {
        if (submitted || minecraft.screen != this) return;
        submitted = true;
        if (minecraft.getConnection() == connection && minecraft.player != null && minecraft.player.isAlive()) {
            ModNetwork.sendToServer(new ScrollPayloads.Finish(page.token(), save,
                    save ? name.getValue() : "", save ? editor.getValue() : ""));
        }
        minecraft.setScreen(null);
    }

    @Override public void onClose() { finish(false); }
    @Override public boolean isPauseScreen() { return false; }
}
