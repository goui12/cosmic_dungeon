package net.goui.cosmicdungeon.client.screen.spawner;

import net.minecraft.client.gui.GuiGraphics;

final class SpawnerManagementScreen extends SpawnerEditorChildScreen {
    SpawnerManagementScreen(SpawnerEditorScreen owner) { super("Drops and preset files", owner, owner); }
    @Override protected void init() {
        panel = SpawnerEditorLayout.fit(width, height);
        int y = panel.y() + 34, col = (w() - 8) / 2;
        button("Drop table", x(), y, col, () -> minecraft.setScreen(new SpawnerLootScreen(owner, this)), "Edit the independent item drops for this spawner.");
        button("Preset files", x() + col + 8, y, col, () -> minecraft.setScreen(new SpawnerPresetScreen(owner, this)),
                "Browse, save, load or delete named server files and assign the five existing shortcuts. Loading changes only the editor draft.");
        button("Back", x() + w() - 70, panel.footerY(), 70, this::onClose, "Return to the main spawner draft.");
    }
    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        frame(g, "Spawner / drops and preset files"); super.render(g, mx, my, delta);
    }
}
