package net.goui.cosmicdungeon.client.video;

import java.lang.ref.WeakReference;
import net.goui.cosmicdungeon.client.screen.ClassSelectorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;

/** A NeoForge GUI layer leaves the current menu alive while the local presentation runs. */
public final class QuestIntroScreen extends Screen {
    private static final Pending<ClientPacketListener> pending = new Pending<>();

    static final class Pending<T> {
        private WeakReference<T> requester = new WeakReference<>(null);
        private int menu;

        void expect(T connection, int containerId) {
            requester = new WeakReference<>(connection);
            menu = containerId;
        }

        boolean take(T connection, int containerId) {
            if (connection == null || requester.get() != connection || menu != containerId) return false;
            requester.clear();
            return true;
        }
    }
    private final Screen parent;
    private final QuestIntro intro = new QuestIntro();

    private QuestIntroScreen(Screen parent) {
        super(Component.translatable("cosmicdungeon.intro.title"));
        this.parent = parent;
    }

    public static void expectingConfirmation(int containerId) {
        pending.expect(Minecraft.getInstance().getConnection(), containerId);
    }

    public static void confirmed(int containerId) {
        var mc = Minecraft.getInstance();
        var connection = mc.getConnection();
        if (mc.player == null || !pending.take(connection, containerId)) return;
        // The only sender is the server's committed, personal AGREEMENT -> MAP transition.
        // Even when the player closed the selector before its response arrived, present the confirmation.
        var overlay = new QuestIntroScreen(mc.screen);
        overlay.intro.accepted();
        if (overlay.parent == null) mc.setScreen(overlay); // also releases the cursor
        else mc.pushGuiLayer(overlay);
    }

    /** Continue applying selector updates underneath the film, including after a window resize. */
    public static ClassSelectorScreen selector(Screen top, int containerId) {
        Screen target = top instanceof QuestIntroScreen overlay ? overlay.parent : top;
        return target instanceof ClassSelectorScreen selector && selector.getMenu().containerId == containerId
                ? selector : null;
    }

    @Override
    protected void init() {
        int w = Math.min(100, Math.max(1, width - 16));
        var label = Component.translatable(intro.state() == QuestIntro.State.PLAYING
                ? "cosmicdungeon.intro.skip" : "cosmicdungeon.intro.continue");
        var action = addRenderableWidget(Button.builder(label, button -> onClose())
                .bounds((width - w) / 2, Math.max(0, height - 30), w, 20)
                .createNarration(ignored -> intro.state() == QuestIntro.State.PLAYING
                        ? label : message().copy().append(" ").append(label)).build());
        setFocused(action);
    }

    private Component message() {
        return Component.translatable(intro.state() == QuestIntro.State.MISSING
                ? "cosmicdungeon.intro.missing" : "cosmicdungeon.intro.failed");
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        var previous = intro.state();
        intro.render(g, width, height);
        if (!intro.active()) {
            onClose();
            return;
        }
        if (intro.state() != previous) rebuildWidgets();
        if (intro.state() != QuestIntro.State.PLAYING) {
            var lines = font.split(message(), Math.max(1, Math.min(width - 24, 360)));
            int y = Math.max(4, (height - 30 - lines.size() * (font.lineHeight + 3)) / 2);
            for (var line : lines) {
                g.drawCenteredString(font, line, width / 2, y, 0xFFFFFFFF);
                y += font.lineHeight + 3;
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override public void onClose() { Minecraft.getInstance().popGuiLayer(); }

    @Override public void removed() { intro.dismiss(); }
}
