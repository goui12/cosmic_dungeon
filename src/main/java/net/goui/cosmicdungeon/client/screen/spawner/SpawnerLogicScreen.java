package net.goui.cosmicdungeon.client.screen.spawner;

import java.util.*;
import java.util.function.*;
import net.goui.cosmicdungeon.block.entity.EncounterSettings;
import net.goui.cosmicdungeon.block.entity.SpawnerTraits.Buff;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.*;
import static net.goui.cosmicdungeon.block.entity.EncounterSettings.*;

/** Editing a child never mutates the block or the parent's draft until Done. */
final class SpawnerLogicScreen extends SpawnerEditorChildScreen {
    private static final class Negative {
        String id, level = "1", seconds = "5", cooldown = "12", range = "8";
        boolean area;
        Negative(String id) { this.id = id; }
        Negative(Debuff d) {
            id = d.id(); level = "" + d.level(); cooldown = "" + d.cooldown(); area = d.area();
            if (d.seconds() > 0) seconds = "" + d.seconds();
            range = "" + d.range();
        }
        Debuff value() {
            return new Debuff(id, Integer.parseInt(level), instant(id) ? 0 : Integer.parseInt(seconds),
                    Integer.parseInt(cooldown), area, Integer.parseInt(range));
        }
    }
    private static final class Trigger {
        Condition condition = Condition.HEALTH;
        Operator operator = Operator.LT;
        Mode mode = Mode.EDGE;
        String id, percent = "5", cooldown = "12";
        Trigger(String id) { this.id = id; }
        Trigger(Rule r) {
            condition = r.condition(); operator = r.operator(); mode = r.mode();
            percent = "" + r.percent(); id = r.id(); cooldown = "" + r.cooldown();
        }
    }
    private final EncounterSettings original;
    private final List<Buff> buffs;
    private final List<Negative> negatives = new ArrayList<>();
    private final List<Trigger> triggers = new ArrayList<>();
    private final Consumer<EncounterSettings> save;
    private boolean rules;
    private int negativeIndex, triggerIndex;
    private String error = "";

    SpawnerLogicScreen(SpawnerBuffScreen parent, EncounterSettings value, List<Buff> buffs,
                       boolean rules, Consumer<EncounterSettings> save) {
        super("Debuffs and triggers", parent.owner(), parent);
        this.save = save; this.rules = rules; this.buffs = buffs; original = value;
        value.debuffs().forEach(d -> negatives.add(new Negative(d)));
        value.rules().forEach(r -> triggers.add(new Trigger(r)));
    }
    private static MobEffect effect(String id) {
        return BuiltInRegistries.MOB_EFFECT.getOptional(ResourceLocation.parse(id)).orElseThrow();
    }
    private static String name(String id) { return effect(id).getDisplayName().getString(); }
    private static boolean instant(String id) { return effect(id).isInstantenous(); }
    private void choose(String title, List<String> values, Function<String, String> label, Consumer<String> selected) {
        if (values.isEmpty()) { error = "Enable a buff or add a debuff first."; return; }
        error = "";
        minecraft.setScreen(new SpawnerChoiceScreen(this, title, values, label, selected));
    }
    private void harmful(Consumer<String> selected) {
        var ids = BuiltInRegistries.MOB_EFFECT.stream().filter(e -> e.getCategory() == MobEffectCategory.HARMFUL)
                .map(e -> BuiltInRegistries.MOB_EFFECT.getKey(e).toString()).sorted(Comparator.comparing(SpawnerLogicScreen::name)).toList();
        choose("Choose a debuff", ids, SpawnerLogicScreen::name, selected);
    }
    private void then(Consumer<String> selected) {
        var ids = new ArrayList<String>();
        buffs.forEach(b -> ids.add(b.id()));
        negatives.forEach(d -> ids.add(d.id));
        choose("THEN • Configured effects", ids, id -> name(id) + (isNegative(id) ? " • Player" : " • Self"), selected);
    }
    private boolean isNegative(String id) { return negatives.stream().anyMatch(d -> d.id.equals(id)); }
    private void number(int x, int y, int width, String value, String tip, int max, Consumer<String> change) {
        var box = addRenderableWidget(new EditBox(font, x, y, width, 20, Component.literal(tip)));
        box.setMaxLength(5); box.setValue(value); box.setTooltip(Tooltip.create(Component.literal(tip)));
        box.setFilter(s -> s.isEmpty() || s.matches("[0-9]{1,5}") && Integer.parseInt(s) <= max);
        box.setResponder(v -> { error = ""; change.accept(v); });
    }
    private void page(int index) {
        if (rules) triggerIndex = Math.max(0, index);
        else negativeIndex = Math.max(0, index);
        error = ""; rebuildWidgets();
    }
    @Override protected void init() {
        panel = SpawnerEditorLayout.fit(width, height);
        int y = panel.y() + 29;
        int n = rules ? triggers.size() : negatives.size();
        int i = rules ? triggerIndex : negativeIndex;
        button(rules ? "Debuffs" : "Triggers", x(), y, 76, () -> { rules = !rules; error = ""; rebuildWidgets(); },
                rules ? "Configure negative effects." : "Set conditions for enabled effects.");
        button("<", x() + 80, y, 22, () -> page(i - 1), "Previous").active = i > 0;
        button(">", x() + 106, y, 22, () -> page(i + 1), "Next").active = i + 1 < n;
        button("+ Add", x() + w() - 120, y, 56, () -> {
            if (rules) then(id -> { triggers.add(new Trigger(id)); triggerIndex = n; });
            else harmful(id -> { negatives.add(new Negative(id)); negativeIndex = n; });
        }, rules ? "Add a trigger for a configured effect." : "Add a harmful effect.").active = n < LIMIT;
        button("Delete", x() + w() - 60, y, 60, () -> {
            if (rules) triggers.remove(i); else negatives.remove(i);
            page(Math.min(n - 2, i));
        }, "Remove this entry. Check for missing effects before Done.").active = n > 0;
        if (n != 0) {
            if (rules) trigger(triggers.get(i), y + 30);
            else negative(negatives.get(i), y + 38);
        }
        button("Cancel", x(), panel.footerY(), 70, this::onClose, "Discard changes to debuffs and triggers.");
        button("Done", x() + w() - 70, panel.footerY(), 70, this::done, "Return to Buffs. Click Done there to update your draft.");
    }
    private void negative(Negative d, int y) {
        int right = x() + w();
        button(font.plainSubstrByWidth(name(d.id), w() - 98) + " ▾", x(), y, w() - 82,
                () -> harmful(id -> d.id = id), d.id);
        number(right - 78, y, 78, d.cooldown, "Cooldown in seconds, shared by all triggers on this debuff", 86400, v -> d.cooldown = v);
        number(x(), y + 37, 46, d.level, "Level 1–10", 10, v -> d.level = v);
        if (instant(d.id)) button("Instant", x() + 50, y + 37, 68, () -> {}, "No duration.").active = false;
        else number(x() + 50, y + 37, 68, d.seconds, "Duration in seconds", 86400, v -> d.seconds = v);
        number(x() + 122, y + 37, 44, d.range, "Visible players within 1–64 blocks", 64, v -> d.range = v);
        button(d.area ? "All in range" : "Current target", x() + 170, y + 37, w() - 170,
                () -> { d.area = !d.area; rebuildWidgets(); }, "Living Dungeoneers in the active run. Requires line of sight.");
    }
    private void trigger(Trigger r, int y) {
        button(r.condition.label + " ▾", x() + 18, y, w() - 144,
                () -> choose("IF • Condition", Arrays.stream(Condition.values()).map(Enum::name).toList(),
                        v -> Condition.valueOf(v).label, v -> r.condition = Condition.valueOf(v)), "Search percentage conditions.");
        button(r.operator.symbol + " ▾", x() + w() - 122, y, 45,
                () -> choose("Comparison", Arrays.stream(Operator.values()).map(Enum::name).toList(),
                        v -> Operator.valueOf(v).symbol, v -> r.operator = Operator.valueOf(v)), "Compare the whole percentage.");
        number(x() + w() - 73, y, 53, r.percent, "Whole percentage from 0 to 100", 100, v -> r.percent = v);
        button(name(r.id) + " ▾", x() + 36, y + 24, w() - 36,
                () -> then(id -> r.id = id), "A linked effect only fires from its triggers.");
        button(r.mode.label + " ▾", x(), y + 48, w() - 133,
                () -> choose("Timing", Arrays.stream(Mode.values()).map(Enum::name).toList(),
                        v -> Mode.valueOf(v).label, v -> r.mode = Mode.valueOf(v)), "Crossing rearms after false. Crossings during cooldown are skipped.");
        if (isNegative(r.id)) button("Debuff cooldown", x() + w() - 129, y + 48, 129, () -> { rules = false;
            for (int i = 0; i < negatives.size(); i++) if (negatives.get(i).id.equals(r.id)) negativeIndex = i;
            rebuildWidgets();
        }, "Edit the shared cooldown on the debuff.");
        else number(x() + w() - 60, y + 48, 60, r.cooldown, "Shared buff cooldown in seconds", 86400, v -> {
            for (var other : triggers) if (r.id.equals(other.id)) other.cooldown = v;
        });
    }
    private void done() {
        try {
            var ds = negatives.stream().map(Negative::value).toList();
            var rs = new ArrayList<Rule>();
            for (var r : triggers) {
                int cd = ds.stream().filter(d -> d.id().equals(r.id)).map(Debuff::cooldown).findFirst()
                        .orElseGet(() -> Integer.parseInt(r.cooldown));
                rs.add(new Rule(r.condition, r.operator, Integer.parseInt(r.percent), r.id, r.mode, cd));
            }
            var settings = new EncounterSettings(original.trace(), original.particle(), ds, rs);
            error = settings.error(buffs);
            if (!error.isEmpty()) return;
            save.accept(settings); onClose();
        } catch (NumberFormatException e) { error = "Fill in each numeric field."; }
    }
    private void label(GuiGraphics g, String value, int x, int y) { g.drawString(font, value, x, y, 0xFFACD8FF, false); }
    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        int n = rules ? triggers.size() : negatives.size();
        int i = rules ? triggerIndex : negativeIndex;
        frame(g, "Buffs / " + (rules ? "Logix triggers" : "Player debuffs") + (n == 0 ? "" : "   " + (i + 1) + " / " + n));
        int y = panel.y() + 59;
        if (n == 0) g.drawWordWrap(font, Component.literal(rules ? "Add a trigger to control a configured effect. Unlinked buffs apply at spawn." :
                "Add a debuff to cast on eligible players. Without a trigger it casts on cooldown."), x(), y, w(), 0xFFDDE5EB);
        else if (rules) {
            label(g, "IF", x(), y + 6); label(g, "%", x() + w() - 14, y + 6);
            label(g, "THEN", x(), y + 30);
            if (!isNegative(triggers.get(i).id)) label(g, "Cooldown s", x() + w() - 128, y + 54);
        } else {
            label(g, "Debuff", x(), y - 3); label(g, "Cooldown s", x() + w() - 78, y - 3);
            label(g, "Level", x(), y + 34); label(g, "Duration s", x() + 50, y + 34);
            label(g, "Range", x() + 122, y + 34); label(g, "Target", x() + 170, y + 34);
        }
        g.drawString(font, font.plainSubstrByWidth(error, w()), x(), panel.footerY() - 12, 0xFFFF9988, false);
        super.render(g, mx, my, t);
    }
}
