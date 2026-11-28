// file: src/main/java/net/goui/cosmicdungeon/client/screen/ClassSelectorScreen.java
package net.goui.cosmicdungeon.client.screen;

import net.goui.cosmicdungeon.menu.ClassSelectorMenu;
import net.goui.cosmicdungeon.client.video.QuestIntro;
import net.minecraft.client.input.MouseButtonEvent;
import net.goui.cosmicdungeon.network.ClassPayloads;
import net.goui.cosmicdungeon.playerclass.api.ClassKeys;
import net.goui.cosmicdungeon.playerclass.api.ClassNet;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

public final class ClassSelectorScreen extends AbstractContainerScreen<ClassSelectorMenu> {

    private boolean loading = true;
    private final QuestIntro intro = new QuestIntro();
    private Button introAction;
    private boolean consumeIntroRelease;
    private boolean awaitingAgreement;
    private final TamsinReplay replay = new TamsinReplay();
    private final D1PartyPanel partyPanel = new D1PartyPanel();
    private final TamsinTaxPanel taxPanel = new TamsinTaxPanel();
    private String activeClass = "";
    private net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage stage =
            net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.SELECTOR;
    private static final net.minecraft.resources.ResourceLocation TAMSIN_MAP =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "textures/gui/tamsin_d1_map.png");
    private boolean mapArtwork;

    private final List<String> available = new ArrayList<>();

    // --- scrolling list state ---
    private final List<Button> classButtons = new ArrayList<>();
    private int scrollOffsetPx = 0;
    private int maxScrollPx = 0;

    // list viewport (computed during rebuild)
    private int listX, listY, listW, listH;

    // layout tuning
    private static final int HEADER_H = 34;          // top padding + title/current text zone
    private static final int LIST_PAD_BOTTOM = 36;   // bottom padding
    private static final int ROW_SPACING = 24;       // vertical step between buttons
    private static final int BTN_H = 20;

    // scissor handling (we enable inside renderBg and disable after super.render)
    private boolean scissorEnabledThisFrame = false;

    public ClassSelectorScreen(ClassSelectorMenu menu, Inventory inv, Component title) {
        super(menu, inv, Component.empty());
        this.imageWidth = 360;
        this.imageHeight = 240;
    }

    /* -------------------- localization helpers -------------------- */

    static Component className(String classId) {
        if (classId == null || classId.isBlank()) return Component.empty();

        // Normalize to known IDs so hacked/unknown ids don't become missing lang spam.
        classId = ClassKeys.clamp(classId);

        if (ClassKeys.CLASS_ID_NONE.equals(classId)) {
            return Component.translatable("playerclass.cosmicdungeon.none");
        }

        return Component.translatable("playerclass.cosmicdungeon." + classId);
    }

    private static Component classButtonLabel(String classId, boolean isActive) {
        Component name = className(classId);

        // Keep your "✓ " prefix, but don't lose localization.
        if (isActive) {
            return Component.literal("✓ ").append(name);
        }
        return name;
    }

    private static boolean isDisabledClassSelection(String classId) {
        return ClassKeys.CLASS_ID_METALMANCER.equals(classId)
                || ClassKeys.CLASS_ID_DEADEYE.equals(classId);
    }

    @Override
    protected void init() {
        super.init();
        this.mapArtwork = this.minecraft != null && this.minecraft.getResourceManager().getResource(TAMSIN_MAP).isPresent();
        this.loading = true;
        this.available.clear();
        this.scrollOffsetPx = 0;
        this.maxScrollPx = 0;
        this.clearWidgets();
        this.classButtons.clear();

        rebuildSelectorWidgets();
        ClassNet.requestSelectorData();
    }

    // IMPORTANT: Screen has a protected rebuildWidgets(), so do NOT define a private method with that name.
    private void rebuildSelectorWidgets() {
        this.clearWidgets();
        this.classButtons.clear();
        this.scissorEnabledThisFrame = false;
        if (intro.active()) {
            int buttonWidth = Math.min(100, Math.max(1, width - 16));
            var label = Component.translatable(intro.state() == QuestIntro.State.PLAYING
                    ? "cosmicdungeon.intro.skip" : "cosmicdungeon.intro.continue");
            introAction = addRenderableWidget(Button.builder(label, button -> dismissIntro())
                    .bounds((width - buttonWidth) / 2, Math.max(0, height - 30), buttonWidth, 20)
                    .createNarration(defaultText -> intro.state() == QuestIntro.State.PLAYING
                            ? label : introMessage().copy().append(" ").append(label)).build());
            setFocused(introAction);
            return;
        }
        introAction = null;

        if (!loading && displayedStage() == net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.MAP) {
            var map = TamsinMapLayout.forViewport(this.width, this.height);
            this.imageWidth = map.width();
            this.imageHeight = map.height();
        } else if (!loading && displayedStage() == net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.READY) {
            var box = D1PartyPanelLayout.forViewport(this.width, this.height);
            this.imageWidth = box.width();
            this.imageHeight = box.height();
        } else {
            this.imageWidth = 360;
            this.imageHeight = 240;
        }
        this.leftPos = (this.width - this.imageWidth) / 2;
        this.topPos = (this.height - this.imageHeight) / 2;
        int x = this.leftPos;
        int y = this.topPos;

        // Close
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(x + this.imageWidth - 54, y + 6, 48, 18)
                .build());

        // Refresh
        addRenderableWidget(Button.builder(Component.literal("↻"), b -> {
                    this.loading = true;
                    this.scrollOffsetPx = 0;
                    rebuildSelectorWidgets();
                    ClassNet.requestSelectorData();
                })
                .bounds(x + this.imageWidth - 78, y + 6, 20, 18)
                .build());

        if (!loading && TamsinReplay.canStart(stage)) {
            var info = addRenderableWidget(Button.builder(Component.literal("i"), button -> {
                replay.start(stage);
                rebuildSelectorWidgets();
            }).bounds(x + this.imageWidth - 102, y + 6, 20, 18).build());
            info.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                    Component.literal("Replay Tamsin's introduction")));
        }

        // Compute list viewport area (used for scissor + scroll hit-test)
        this.listX = x + 18;
        this.listY = y + HEADER_H;
        this.listW = this.imageWidth - 36;
        this.listH = this.imageHeight - HEADER_H - LIST_PAD_BOTTOM;

        if (loading) {
            addRenderableWidget(Button.builder(Component.literal("Contacting server…"), b -> {})
                    .bounds(x + 18, y + HEADER_H, this.imageWidth - 36, 20)
                    .build());
            return;
        }

        if (displayedStage() == net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.AGREEMENT) {
            addRenderableWidget(Button.builder(Component.literal("Yes"), b -> tamsinAction("yes"))
                    .bounds(x + 18, y + imageHeight - 27, 92, 20).build());
            addRenderableWidget(Button.builder(Component.literal("No"), b -> tamsinAction("no"))
                    .bounds(x + 120, y + imageHeight - 27, 92, 20).build());
            return;
        }
        if (displayedStage() == net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.MAP) {
            addRenderableWidget(Button.builder(Component.literal("Continue"), b -> tamsinAction("continue"))
                    .bounds(x + 18, y + imageHeight - 27, imageWidth - 36, 20).build());
            return;
        }

        if (displayedStage() == net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.TAX) {
            taxPanel.build(font, widget -> addRenderableWidget(widget), this::rebuildSelectorWidgets, x, y, menu.containerId);
            return;
        }
        if (displayedStage() == net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.READY) {
            partyPanel.build(font, widget -> addRenderableWidget(widget), this::rebuildSelectorWidgets, x, y, menu.containerId,
                    new D1PartyPanelLayout(imageWidth, imageHeight),
                    minecraft.player == null ? null : minecraft.player.getGameProfile().name());
            return;
        }
        var group = addRenderableWidget(Button.builder(Component.literal("Group"), button ->
                net.goui.cosmicdungeon.network.ModNetwork.sendToServer(
                        new net.goui.cosmicdungeon.network.PartyPayloads.Action(menu.containerId, 0, "group", "")))
                .bounds(x + 18, y + imageHeight - 27, imageWidth - 36, 20).build());
        group.active = activeClass != null && !activeClass.isBlank() && !ClassKeys.CLASS_ID_NONE.equals(activeClass)
                && !isDisabledClassSelection(activeClass);
        // Build class buttons (positions set in updateButtonLayout())
        int i = 0;
        for (String cls : available) {
            if (isDisabledClassSelection(cls) || ClassKeys.CLASS_ID_NONE.equals(cls)) continue;
            boolean isActive = cls != null && cls.equals(activeClass);

            Button btn = Button.builder(classButtonLabel(cls, isActive), b -> {
                        if (isDisabledClassSelection(cls)) return;

                        this.loading = true;
                        rebuildSelectorWidgets();

                        // IMPORTANT: still send the RAW ID to server
                        ClassNet.requestSelectClass(menu.containerId, cls);
                    })
                    // temporary bounds; real y is applied in updateButtonLayout()
                    .bounds(listX, listY + (i * ROW_SPACING), listW, BTN_H)
                    .build();

            this.classButtons.add(btn);
            addRenderableWidget(btn);
            i++;
        }

        recomputeMaxScroll();
        clampScroll();
        updateButtonLayout();
    }

    private net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage displayedStage() {
        return replay.display(stage);
    }

    public void onQuestAccepted(int containerId) {
        if (menu.containerId != containerId || !awaitingAgreement) return;
        awaitingAgreement = false;
        intro.accepted();
        rebuildSelectorWidgets();
    }

    private Component introMessage() {
        return Component.translatable(intro.state() == QuestIntro.State.MISSING
                ? "cosmicdungeon.intro.missing" : "cosmicdungeon.intro.failed");
    }

    private void dismissIntro() {
        intro.dismiss();
        rebuildSelectorWidgets();
    }

    @Override
    public void removed() {
        intro.dismiss();
        super.removed();
    }

    private void tamsinAction(String action) {
        if (replay.action(action)) {
            rebuildSelectorWidgets();
            return;
        }
        awaitingAgreement = stage == net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.AGREEMENT && "yes".equals(action);
        this.loading = true;
        rebuildSelectorWidgets();
        net.goui.cosmicdungeon.network.ModNetwork.sendToServer(new ClassPayloads.C2S_TamsinAction(menu.containerId, action));
    }

    private int paragraph(GuiGraphics graphics, String text, int x, int y, int width, int color) {
        for (var line : font.split(Component.literal(text), width)) {
            graphics.drawString(font, line, x, y, color, false);
            y += font.lineHeight + 3;
        }
        return y;
    }

    private boolean renderConversation(GuiGraphics g, int x, int y) {
        switch (displayedStage()) {
            case AGREEMENT -> {
                int next = paragraph(g, "I found a map to something valuable underground.",
                        x + 18, y + 43, imageWidth - 36, 0xFFFFFFFF);
                next = paragraph(g, "If you survive, I want a cut of what you bring back.",
                        x + 18, next + 12, imageWidth - 36, 0xFFFFFFFF);
                paragraph(g, "Do we have an agreement?", x + 18, next + 12, imageWidth - 36, 0xFFFFFFAA);
                return true;
            }
            case MAP -> {
                g.drawString(font, "A route into the depths", x + 18, y + 32, 0xFFFFFFFF, false);
                int edge = imageHeight - 90;
                int mx = x + (imageWidth - edge) / 2, my = y + 44;
                if (mapArtwork) {
                    // Full square 516px artwork; transparent tattered edges are preserved.
                    g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, TAMSIN_MAP,
                            mx, my, 0.0F, 0.0F, edge, edge, TamsinMapLayout.TEXTURE_SIZE,
                            TamsinMapLayout.TEXTURE_SIZE, TamsinMapLayout.TEXTURE_SIZE, TamsinMapLayout.TEXTURE_SIZE);
                } else {
                    g.drawString(font, "Map artwork unavailable.", mx, my + edge / 2, 0xFFCCCCCC, false);
                }
                g.drawString(font, "Choose a class, then start your adventure.", x + 18,
                        my + edge + 7, 0xFFCCCCCC, false);
                return true;
            }
            case TAX -> { taxPanel.render(g, font, x, y); return true; }
            case READY -> {
                partyPanel.render(g, font, x, y, new D1PartyPanelLayout(imageWidth, imageHeight));
                return true;
            }
            default -> { return false; }
        }
    }

    private void recomputeMaxScroll() {
        int totalContentH = this.classButtons.size() * ROW_SPACING;
        this.maxScrollPx = Math.max(0, totalContentH - this.listH);
    }

    private void clampScroll() {
        if (this.scrollOffsetPx < 0) this.scrollOffsetPx = 0;
        if (this.scrollOffsetPx > this.maxScrollPx) this.scrollOffsetPx = this.maxScrollPx;
    }

    private void updateButtonLayout() {
        for (int i = 0; i < this.classButtons.size(); i++) {
            Button btn = this.classButtons.get(i);

            int y = this.listY + (i * ROW_SPACING) - this.scrollOffsetPx;

            // move button
            btn.setX(this.listX);
            btn.setY(y);

            // only show buttons inside (or slightly overlapping) the viewport
            boolean inView = y >= this.listY && y + BTN_H <= this.listY + this.listH;
            btn.visible = inView;
            btn.active = true; // disabled class buttons stay shaded and unclickable
        }
    }

    private boolean isMouseOverList(double mouseX, double mouseY) {
        return mouseX >= this.listX && mouseX < (this.listX + this.listW)
                && mouseY >= this.listY && mouseY < (this.listY + this.listH);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (intro.active()) return true;
        // Only scroll when hovering the list area and there is something to scroll
        if (!this.loading && this.maxScrollPx > 0 && isMouseOverList(mouseX, mouseY)) {
            // wheel up (positive) should move content up => decrease offset
            int delta = (int) Math.round(scrollY * ROW_SPACING);
            this.scrollOffsetPx -= delta;

            clampScroll();
            updateButtonLayout();
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (intro.active()) {
            consumeIntroRelease = true;
            introAction.mouseClicked(event, doubleClick);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (consumeIntroRelease || intro.active()) {
            consumeIntroRelease = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return intro.active() || consumeIntroRelease || super.mouseDragged(event, dx, dy);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x1 = this.leftPos;
        int y1 = this.topPos;
        int x2 = x1 + this.imageWidth;
        int y2 = y1 + this.imageHeight;

        // panel background
        g.fill(x1, y1, x2, y2, 0xAA000000);

        // header text
        g.drawString(this.font, displayedStage() == net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.SELECTOR
                ? "Tamsin: Choose class" : "Tamsin Vane", x1 + 10, y1 + 10, 0xFFFFFFFF, false);

        if (!loading && renderConversation(g, x1, y1)) return;
        if (!loading) {
            Component current = className(activeClass);
            Component line = Component.literal("Current: ").append(current);

            g.drawString(this.font, line, x1 + 10, y1 + 22, 0xFFCCCCCC, false);
        }

        // list viewport background (slightly different shade)
        g.fill(this.listX, this.listY, this.listX + this.listW, this.listY + this.listH, 0x33000000);

        // enable scissor so the button list clips inside list viewport
        // Class rows are fully bounded; header and Ready buttons must not be scissored away.
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (intro.active()) {
            var previous = intro.state();
            g.fill(0, 0, width, height, 0xFF000000);
            intro.render(g, width, height);
            if (previous != intro.state()) rebuildSelectorWidgets();
            if (intro.active()) {
                if (intro.state() != QuestIntro.State.PLAYING) {
                    var lines = font.split(introMessage(), Math.max(1, Math.min(width - 24, 360)));
                    int y = Math.max(4, (height - 30 - lines.size() * (font.lineHeight + 3)) / 2);
                    for (var line : lines) {
                        g.drawCenteredString(font, line, width / 2, y, 0xFFFFFFFF);
                        y += font.lineHeight + 3;
                    }
                }
                introAction.render(g, mouseX, mouseY, partialTick);
                return;
            }
        }
        this.renderBackground(g, mouseX, mouseY, partialTick);

        // super.render will call renderBg (which enables scissor), then render widgets (clipped)
        super.render(g, mouseX, mouseY, partialTick);

        // IMPORTANT: disable scissor after widgets so tooltips + other overlays render normally
        if (this.scissorEnabledThisFrame) {
            g.disableScissor();
            this.scissorEnabledThisFrame = false;
        }

        this.renderTooltip(g, mouseX, mouseY);
        if (!loading && displayedStage() == net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.READY)
            partyPanel.tooltip(g, font, leftPos, topPos, new D1PartyPanelLayout(imageWidth, imageHeight), mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // no default labels
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (intro.active()) {
            if (event.isEscape()) dismissIntro();
            else introAction.keyPressed(event);
            return true;
        }
        // This NPC dialog is not an inventory toggle. Character events still reach the focused EditBox.
        if (!event.isEscape() && (event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_E
                || this.minecraft != null && this.minecraft.options.keyInventory.isActiveAndMatches(
                        com.mojang.blaze3d.platform.InputConstants.getKey(event)))) {
            if (getFocused() != null) getFocused().keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /* -------------------- network entry points -------------------- */

    public static void onTaxView(net.goui.cosmicdungeon.network.TamsinTaxPayloads.View payload) {
        Minecraft.getInstance().execute(() -> {
            if (!(Minecraft.getInstance().screen instanceof ClassSelectorScreen screen)
                    || screen.menu.containerId != payload.containerId()) return;
            screen.taxPanel.setView(payload);
            screen.rebuildSelectorWidgets();
        });
    }
    public static void onPartyView(net.goui.cosmicdungeon.network.PartyPayloads.View payload) {
        Minecraft.getInstance().execute(() -> {
            if (!(Minecraft.getInstance().screen instanceof ClassSelectorScreen screen)
                    || screen.menu.containerId != payload.containerId()) return;
            screen.partyPanel.setView(payload);
            screen.rebuildSelectorWidgets();
        });
    }

    public static void onSelectorData(ClassPayloads.S2C_SelectorData payload) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!(mc.screen instanceof ClassSelectorScreen screen) || screen.menu.containerId != payload.containerId()) return;
            try { screen.stage = net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.valueOf(payload.stage()); }
            catch (IllegalArgumentException invalid) { return; }
            screen.replay.receive(screen.stage);
            screen.loading = false;
            screen.activeClass = payload.activeClassId() == null ? "" : payload.activeClassId();

            screen.available.clear();
            if (payload.availableClassIds() != null) screen.available.addAll(payload.availableClassIds().stream()
                    .filter(id -> !isDisabledClassSelection(id) && !ClassKeys.CLASS_ID_NONE.equals(id)).toList());

            // reset scroll when new data arrives (optional; remove if you want to keep scroll position)
            screen.scrollOffsetPx = 0;

            screen.rebuildSelectorWidgets();
        });
    }

    public static void onSelectResult(ClassPayloads.S2C_SelectResult payload) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) {
                ChatFormatting col = payload.ok() ? ChatFormatting.GREEN : ChatFormatting.RED;
                mc.player.displayClientMessage(Component.literal(payload.message()).withStyle(col), true);
            }

            if (mc.screen instanceof ClassSelectorScreen screen) {
                // Always refresh after select attempt
                screen.loading = true;
                screen.scrollOffsetPx = 0;
                screen.rebuildSelectorWidgets();
                ClassNet.requestSelectorData();
            }
        });
    }
}
