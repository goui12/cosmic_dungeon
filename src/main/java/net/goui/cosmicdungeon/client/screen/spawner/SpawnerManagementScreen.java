package net.goui.cosmicdungeon.client.screen.spawner;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

final class SpawnerManagementScreen extends SpawnerEditorChildScreen {
    private static final Component SPLIT = Component.literal("The total Trace for each kill is split among eligible party members. Leave blank for the default reward. Enter 0 to award no Trace.");
    private EditBox trace;

    SpawnerManagementScreen(SpawnerEditorScreen owner) { super("Drops and preset files", owner, owner); }
    @Override protected void init() {
        panel = SpawnerEditorLayout.fit(width, height);
        int y = panel.y() + 34, col = (w() - 8) / 2;
        button("Drop table", x(), y, col, () -> minecraft.setScreen(new SpawnerLootScreen(owner, this)), "Edit the independent item drops for this spawner.");
        button("Preset files", x() + col + 8, y, col, () -> minecraft.setScreen(new SpawnerPresetScreen(owner, this)),
                "Browse, save, load or delete named server files and assign the five existing shortcuts. Loading changes only the editor draft.");
        var state = owner.editorState();
        long amount = state.traits().encounter().trace();
        trace = addRenderableWidget(new EditBox(font, x() + 102, y + 32, Math.min(168, w() - 102), 20, Component.literal("Trace per mob")));
        trace.setHint(Component.literal("Default"));
        trace.setValue(amount < 0 ? "" : Long.toString(amount));
        trace.setFilter(v -> {
            if (v.isEmpty()) return true;
            if (!v.matches("[0-9]{1,19}")) return false;
            try { Long.parseLong(v); return true; } catch (NumberFormatException overflow) { return false; }
        });
        trace.setResponder(v -> {
            var traits = state.traits();
            state.traits(traits.withEncounter(traits.encounter().withTrace(v.isEmpty() ? -1 : Long.parseLong(v))));
        });
        button("Back", x() + w() - 70, panel.footerY(), 70, this::onClose, "Return to the main spawner draft.");
    }
    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        frame(g, "Spawner / drops and preset files"); super.render(g, mx, my, delta);
        int y = trace.getY();
        g.drawString(font, "Trace per mob", x(), y + 6, 0xFFE4C98A, false);
        if (trace.isFocused() || trace.isHovered() || mx >= x() && mx < trace.getX() && my >= y && my < y + 20)
            g.setTooltipForNextFrame(font, font.split(SPLIT, Math.min(240, w())), trace.getX(), y + 30);
    }
}
