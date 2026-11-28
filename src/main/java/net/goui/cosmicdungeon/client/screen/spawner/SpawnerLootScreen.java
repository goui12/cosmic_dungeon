package net.goui.cosmicdungeon.client.screen.spawner;

import java.util.ArrayList;
import java.util.List;
import net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset.IntrinsicDropRule.Kind;
import net.goui.cosmicdungeon.spawner.editor.SpawnerLootDraft.Rule;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** A separate row for every authored roll. */
final class SpawnerLootScreen extends SpawnerEditorChildScreen {
    private record Row(Button button, ItemStack icon, String detail) {}
    private final SpawnerLootState state;
    private final List<Row> rows = new ArrayList<>();
    private int index;
    private String notice = "";
    private Button save;
    SpawnerLootScreen(SpawnerEditorScreen owner, Screen back) {
        super("Spawner drop table", owner, back);
        state = new SpawnerLootState(owner.lootSnapshot(), owner.lootDraft());
    }
    private int capacity() { return Math.max(1, (panel.footerY() - (panel.y() + 79) - 25) / 22); }
    @Override protected void init() {
        panel = SpawnerEditorLayout.fit(width, height); rows.clear();
        list();
        save = button("Save loot", x() + w() - 148, panel.footerY(), 80, () -> {
            if (!state.error().isEmpty()) { notice = state.error(); return; }
            owner.saveLoot(state.draft()); minecraft.setScreen(back);
        }, "Keep these loot edits in the spawner draft. Main Apply commits them atomically with the other spawner changes.");
        button("Cancel", x() + w() - 64, panel.footerY(), 64, this::onClose, "Discard only this nested loot edit and return.");
        updateEnabled();
    }
    private void list() {
        int controlsY = panel.y() + 35;
        button("Add item", x(), controlsY, Math.min(140, w() - 65), () -> {
            if (state.rules().size() >= 128) { notice = "At most 128 configured rows."; return; }
            edit(new Rule(SpawnerLootState.newId(), "minecraft:bone", 1f, 1, Kind.CUSTOM_ADDITION));
        }, "Choose an item and set its drop chance and count.");
        var rules = state.rules();
        index = SpawnerEditorLayout.page(index, rules.size(), capacity());
        button("<", x() + w() - 54, controlsY, 24, () -> { index--; rebuildWidgets(); }, "Previous page").active = index > 0;
        button(">", x() + w() - 26, controlsY, 24, () -> { index++; rebuildWidgets(); }, "Next page").active = (index + 1) * capacity() < rules.size();
        for (int row = 0; row < capacity(); row++) {
            int i = index * capacity() + row;
            if (i >= rules.size()) break;
            Rule rule = rules.get(i);
            var stack = stack(rule, minecraft.level.registryAccess());
            String label = (stack.isEmpty() ? rule.itemId() : stack.getHoverName().getString()) + " x" + rule.count()
                    + " / " + SpawnerLootState.percent(rule.chance()) + "%";
            String detail = "Select to edit the count and chance or remove this row.";
            Button button = button("     " + font.plainSubstrByWidth(label, w() - 30), x(), panel.y() + 63 + row * 22,
                    w(), () -> edit(rule), detail);
            button.setTooltip(null);
            rows.add(new Row(button, stack, detail));
        }
    }
    static ItemStack stack(Rule rule, net.minecraft.core.HolderLookup.Provider registries) {
        var item = ResourceLocation.tryParse(rule.itemId());
        return item == null ? ItemStack.EMPTY : net.goui.cosmicdungeon.block.entity.SpawnerLootStack.resolve(item,rule.template(),registries);
    }
    private void edit(Rule rule) {
        minecraft.setScreen(new SpawnerLootRuleScreen(owner, this, rule, saved -> {
            if (!state.save(saved)) notice = "At most 128 configured rows.";
        }, () -> state.remove(rule.id())));
    }
    static ItemStack icon(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(key).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }
    static String itemName(String id) { ItemStack stack = icon(id); return stack.isEmpty() ? id : stack.getHoverName().getString(); }
    private void updateEnabled() {
        if (owner.libraryPending()) for (var child : children()) if (child instanceof AbstractWidget widget) widget.active = false;
        if (save != null) save.active = !owner.libraryPending() && state.error().isEmpty();
    }
    @Override public void tick() { super.tick(); updateEnabled(); }
    @Override public void onClose() {
        if (owner.libraryPending()) { notice = "Waiting for the server operation."; return; }
        super.onClose();
    }
    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        frame(g, notice.isEmpty() ? "Spawner / drop table" : notice);
        if (rows.isEmpty()) g.drawString(font, "No items will drop.", x(), panel.y() + 69, 0xFFBBBBBB, false);
        super.render(g, mx, my, delta);
        for (Row row : rows) {
            g.renderItem(row.icon(), row.button().getX() + 3, row.button().getY() + 2);
            if (row.button().isMouseOver(mx, my) || (row.button().isFocused() && minecraft.getLastInputType().isKeyboard())) {
                var lines = row.icon().isEmpty() ? new ArrayList<Component>() : new ArrayList<>(getTooltipFromItem(minecraft, row.icon()));
                for (String line : row.detail().split("\n")) lines.add(Component.literal(line));
                g.setTooltipForNextFrame(font, lines, row.icon().getTooltipImage(), row.icon(), mx, my);
            }
        }
        if (mx >= panel.x() && mx < panel.x() + panel.width() && my >= panel.y() && my < panel.y() + 24 && !notice.isEmpty())
            g.setTooltipForNextFrame(font, font.split(Component.literal(notice), Math.max(120, width - 32)), mx, my);
    }
}
