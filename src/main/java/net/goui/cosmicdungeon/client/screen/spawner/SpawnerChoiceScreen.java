package net.goui.cosmicdungeon.client.screen.spawner;

import java.util.*;
import java.util.function.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Keyboard focus stays in the search box while the visible choices change. */
final class SpawnerChoiceScreen extends SpawnerEditorChildScreen {
    private final List<String> values;
    private final Function<String,String> label;
    private final Consumer<String> select;
    private final List<Button> rows = new ArrayList<>();
    private List<String> matches;
    private Button prev, next;
    private int page;
    private String query = "";

    SpawnerChoiceScreen(SpawnerEditorChildScreen parent, String heading, List<String> values,
                         Function<String,String> label, Consumer<String> select) {
        super(heading, parent.owner(), parent);
        this.values = values; this.label = label; this.select = select;
    }
    @Override protected void init() {
        panel = SpawnerEditorLayout.fit(width, height);
        int top = panel.y() + 30;
        var search = addRenderableWidget(new EditBox(font, x(), top, w(), 20, Component.literal("Search")));
        search.setHint(Component.literal("Type a name or ID, then Tab to select"));
        search.setMaxLength(256);
        search.setValue(query);
        search.setResponder(v -> { query = v; page = 0; update(); });
        setInitialFocus(search);
        rows.clear();
        for (int y = top + 25; y + 20 <= panel.footerY() - 3; y += 22) {
            int row = rows.size();
            rows.add(button("", x(), y, w(), () -> {
                select.accept(matches.get(page * rows.size() + row)); onClose();
            }, ""));
        }
        prev = button("<", x(), panel.footerY(), 30, () -> { page--; update(); }, "Previous page");
        next = button(">", x() + 34, panel.footerY(), 30, () -> { page++; update(); }, "Next page");
        button("Back", x() + w() - 64, panel.footerY(), 64, this::onClose, "Keep the current choice.");
        update();
    }
    private void update() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        matches = values.stream().filter(v -> (label.apply(v) + " " + v).toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing(v -> !label.apply(v).toLowerCase(Locale.ROOT).startsWith(q))).toList();
        page = SpawnerEditorLayout.page(page, matches.size(), rows.size());
        for (int i = 0; i < rows.size(); i++) {
            var b = rows.get(i);
            int index = page * rows.size() + i;
            b.visible = b.active = index < matches.size();
            if (!b.visible) continue;
            var id = matches.get(index);
            String name = label.apply(id);
            String line = id.contains(":") ? name + "   •   " + id : name;
            b.setMessage(Component.literal(font.plainSubstrByWidth(line, w() - 8)));
            b.setTooltip(Tooltip.create(Component.literal(line)));
        }
        prev.active = page > 0;
        next.active = (page + 1) * rows.size() < matches.size();
    }
    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        frame(g, title.getString());
        g.drawString(font, matches.isEmpty() ? "No matches" : matches.size() + " choices • page " + (page + 1),
                x() + 72, panel.footerY() + 6, 0xFFDDE5EB, false);
        super.render(g, mx, my, t);
    }
}
