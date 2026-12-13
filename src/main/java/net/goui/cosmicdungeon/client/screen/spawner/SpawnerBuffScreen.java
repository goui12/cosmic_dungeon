package net.goui.cosmicdungeon.client.screen.spawner;

import java.util.*;
import net.goui.cosmicdungeon.block.entity.SpawnerTraits;
import net.goui.cosmicdungeon.block.entity.SpawnerTraits.Buff;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.*;

/** Stages changes locally until Done. The parent still owns Apply, Cancel and preset operations. */
final class SpawnerBuffScreen extends SpawnerEditorChildScreen {
    private static final String[] LABELS = {"Base HP", "Armor", "Damage ×", "Speed ×"};
    private static final String[] TIPS = {"Blank uses the mob's normal health. Range 1–1024 before dungeon scaling.",
            "Blank preserves base armor. Enter 0–30 before equipment.", "Outgoing melee and ranged damage, 0–100. Normal is 1.",
            "Movement speed, 0–100. Normal is 1."};
    private static final class Row {
        final String id;
        final MobEffect effect;
        boolean enabled, infinite = true;
        String level = "1", seconds = "60";
        Row(MobEffect effect) {
            this.effect = effect;
            id = BuiltInRegistries.MOB_EFFECT.getKey(effect).toString();
        }
    }
    private final List<Row> rows;
    private final SpawnerEditorState state;
    private final String[] stats;
    private String error = "";
    private int page;
    private net.goui.cosmicdungeon.block.entity.EncounterSettings encounter;

    SpawnerBuffScreen(SpawnerEditorScreen owner, SpawnerEditorState state) {
        super("Spawner buffs", owner, owner);
        this.state = state;
        var t = state.traits();
        encounter = t.encounter();
        stats = new String[]{t.health() == 0 ? "" : Double.toString(t.health()),
                t.armor() == -1 ? "" : Double.toString(t.armor()), Double.toString(t.damage()), Double.toString(t.speed())};
        rows = BuiltInRegistries.MOB_EFFECT.stream().filter(e -> e.getCategory() == MobEffectCategory.BENEFICIAL)
                .map(Row::new).sorted(Comparator.comparing(r -> r.effect.getDisplayName().getString())).toList();
        for (var row : rows) for (var b : t.buffs()) {
            if (row.id.equals(net.minecraft.resources.ResourceLocation.parse(b.id()).toString())) {
                row.enabled = true;
                row.level = Integer.toString(b.level());
                row.infinite = b.seconds() == 0;
                if (!row.infinite) row.seconds = Integer.toString(b.seconds());
            }
        }
    }

    private void field(int left, int top, int width, String value, String tip, java.util.function.Consumer<String> change) {
        var box = new EditBox(font, left, top, width, 20, Component.literal(tip));
        box.setMaxLength(24);
        box.setValue(value);
        box.setTooltip(Tooltip.create(Component.literal(tip)));
        box.setResponder(v -> { change.accept(v); error = ""; });
        addRenderableWidget(box);
    }

    private int capacity() { return Math.max(1, (panel.footerY() - panel.y() - 96) / 23); }
    @Override protected void init() {
        panel = SpawnerEditorLayout.fit(width, height);
        int y = panel.y();
        for (int i = 0; i < 4; i++) {
            int at = i;
            field(x() + i * w() / 4, y + 40, w() / 4 - 4, stats[i], TIPS[i], v -> stats[at] = v);
        }
        page = SpawnerEditorLayout.page(page, rows.size(), capacity());
        for (int i = 0; i < capacity(); i++) {
            int index = page * capacity() + i;
            if (index >= rows.size()) break;
            var row = rows.get(index);
            int top = y + 78 + i * 23;
            int right = x() + w();
            String name = row.effect.getDisplayName().getString();
            button(font.plainSubstrByWidth((row.enabled ? "[+] " : "[ ] ") + name, w() - 180), x(), top, w() - 171,
                    () -> { row.enabled = !row.enabled; error = ""; rebuildWidgets(); }, name + " • " + row.id);
            if (!row.enabled) continue;
            field(right - 167, top, 35, row.level, "Level 1–10", v -> row.level = v);
            if (row.effect.isInstantenous()) {
                button("Once", right - 128, top, 128, () -> {}, "Instant effects fire on spawn or when triggered.").active = false;
            } else {
                button(row.infinite ? "Until death" : "Timed", right - 128, top, row.infinite ? 128 : 66,
                        () -> { row.infinite = !row.infinite; error = ""; rebuildWidgets(); },
                        "Switch between until death and a fixed number of seconds.");
                if (!row.infinite) field(right - 58, top, 58, row.seconds, "Duration in seconds, 1–86400", v -> row.seconds = v);
            }
        }
        int footer = panel.footerY();
        button("Debuffs", x() + w() - 137, y + 2, 66, () -> logic(false), "Negative effects cast on players.");
        button("Triggers", x() + w() - 68, y + 2, 68, () -> logic(true), "Logix conditions for buffs and debuffs.");
        button("<", x(), footer, 22, () -> { page--; rebuildWidgets(); }, "Previous effects").active = page > 0;
        button(">", x() + 26, footer, 22, () -> { page++; rebuildWidgets(); }, "Next effects")
                .active = (page + 1) * capacity() < rows.size();
        button("Cancel", x() + w() - 126, footer, 61, this::onClose, "Keep the previous draft.");
        button("Done", x() + w() - 61, footer, 61, this::save, "Return to the draft. Apply on the main screen to change the block.");
    }

    private void logic(boolean rules) {
        var selected = new ArrayList<Buff>();
        for (var row : rows) if (row.enabled) selected.add(new Buff(row.id, 1, 0));
        minecraft.setScreen(new SpawnerLogicScreen(this, encounter, selected, rules, settings -> {
            encounter = settings; error = "";
        }));
    }

    private void save() {
        try {
            var buffs = new ArrayList<Buff>();
            for (var row : rows) if (row.enabled) {
                int seconds = row.infinite ? 0 : Integer.parseInt(row.seconds);
                if (!row.infinite && seconds < 1) { error = "Timed effects need at least one second."; return; }
                buffs.add(new Buff(row.id, Integer.parseInt(row.level), seconds));
            }
            var traits = new SpawnerTraits(stats[0].isBlank() ? 0 : Double.parseDouble(stats[0]),
                    stats[1].isBlank() ? -1 : Double.parseDouble(stats[1]), Double.parseDouble(stats[2]),
                    Double.parseDouble(stats[3]), buffs, encounter);
            error = traits.error();
            if (!error.isEmpty()) return;
            state.traits(traits);
            onClose();
        } catch (NumberFormatException badNumber) { error = "Use numbers for stats and whole numbers for levels and seconds."; }
    }

    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        frame(g, "Entity flags / Buffs");
        for (int i = 0; i < 4; i++) g.drawString(font, LABELS[i], x() + i * w() / 4, panel.y() + 28, 0xFFDDE5EB, false);
        int top = panel.y() + 66;
        g.drawString(font, "Effect", x(), top, 0xFF90CAF9, false);
        g.drawString(font, "Level", x() + w() - 167, top, 0xFF90CAF9, false);
        g.drawString(font, "Duration (seconds)", x() + w() - 128, top, 0xFF90CAF9, false);
        g.drawString(font, font.plainSubstrByWidth(error, w()), x(), panel.footerY() - 13, 0xFFFF9988, false);
        g.drawString(font, (page + 1) + " / " + Math.max(1, (rows.size() + capacity() - 1) / capacity()),
                x() + 55, panel.footerY() + 6, 0xFFDDE5EB, false);
        super.render(g, mx, my, t);
    }
}
