package net.goui.cosmicdungeon.client.screen.settings;

import net.goui.cosmicdungeon.client.SpawnerHudClientConfig;
import net.goui.cosmicdungeon.region.client.RegionRecorder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.*;

final class RegionLookOptionsScreen extends Screen {
    private final Screen parent;
    private boolean dirty;
    RegionLookOptionsScreen(Screen parent) {
        super(Component.literal("Region Look"));
        this.parent = parent;
    }
    @Override protected void init() {
        int x = width / 2 - 100;
        int current = SpawnerHudClientConfig.REGION_WALL_OPACITY.get();
        addRenderableWidget(new AbstractSliderButton(x, height / 2 - 18, 200, 20, label(current), current / 100.0) {
            private int percent() { return (int)Math.round(value * 100); }
            @Override protected void updateMessage() { setMessage(label(percent())); }
            @Override protected void applyValue() {
                if (!RegionRecorder.authorized()) return;
                SpawnerHudClientConfig.REGION_WALL_OPACITY.set(percent());
                dirty = true;
            }
        });
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(x, height / 2 + 44, 200, 20).build());
    }
    private static Component label(int value) { return Component.literal("Wall opacity   " + value + "%"); }
    @Override public void tick() {
        if (!RegionRecorder.authorized()) onClose();
    }
    @Override public void removed() {
        if (dirty) { SpawnerHudClientConfig.save(); dirty = false; }
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public void render(GuiGraphics g, int x, int y, float dt) {
        g.drawCenteredString(font, title, width / 2, height / 2 - 50, 0xFFFFFFFF);
        g.drawCenteredString(font, "At 0% only outlines remain visible.", width / 2, height / 2 + 14, 0xFFCCCCCC);
        super.render(g, x, y, dt);
    }
}
