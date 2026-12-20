package net.goui.cosmicdungeon.console.desktop;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.goui.cosmicdungeon.console.desktop.ConsoleText.Rule;
import net.goui.cosmicdungeon.console.desktop.Layout.Profile;

/** UI changes stay in the shared profile on the Swing event thread. */
final class ConsoleSettings {
    private static final String EXAMPLE = "A Blaze hit another Blaze for 4.";
    private static final UUID SAMPLE = new UUID(0, 0);
    private final Profile profile;
    private final Layout layout;
    private final Runnable changed;
    private final JList<String> list = new JList<>();
    private List<Rule> visible = List.of();
    private Runnable updatePreview;

    ConsoleSettings(Profile profile, Layout layout, Runnable changed) {
        this.profile = profile;
        this.layout = layout;
        this.changed = changed;
    }

    private static JPanel section() {
        var body = new JPanel(new BorderLayout(6, 8));
        body.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        return body;
    }

    private static JButton action(String name, Runnable run) {
        var button = new JButton(name);
        button.addActionListener(e -> run.run());
        return button;
    }

    private static JTextPane preview() {
        var pane = new JTextPane();
        pane.setEditable(false);
        pane.setBackground(new Color(0x10171c));
        pane.setMargin(new Insets(8, 8, 8, 8));
        pane.setFocusable(false);
        return pane;
    }

    JPanel appearance() {
        boolean global = layout == null;
        var body = section();
        var fields = new StyleFields(global ? profile.global : layout.style, !global);
        var header = new JPanel(new BorderLayout(0, 10));
        header.add(new JLabel(global ? "Defaults for current and future consoles"
                : "This console inherits each unset property from global settings."), BorderLayout.NORTH);
        header.add(fields, BorderLayout.CENTER);
        body.add(header, BorderLayout.NORTH);
        var sample = preview();
        updatePreview = () -> {
            sample.setText("");
            var text = global ? new ConsoleText(fields.value(), ConsoleText.INHERIT, List.of(), SAMPLE)
                    : new ConsoleText(profile.global, fields.value(), profile.rules, layout.id);
            text.append(sample.getStyledDocument(), EXAMPLE);
        };
        fields.onChange(updatePreview);
        updatePreview.run();
        body.add(new JScrollPane(sample), BorderLayout.CENTER);
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        var notice = new JLabel(" ");
        fields.onChange(() -> notice.setText("Unsaved changes"));
        actions.add(notice);
        actions.add(action(global ? "Apply defaults" : "Apply appearance", () -> {
            if (global) profile.global = fields.value();
            else layout.style = fields.value();
            changed.run();
            notice.setText("Applied");
        }));
        body.add(actions, BorderLayout.SOUTH);
        return body;
    }

    JPanel rules() {
        var body = section();
        body.add(new JLabel("This console takes priority, then the first rule for each property."), BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        body.add(new JScrollPane(list), BorderLayout.CENTER);
        var buttons = new JPanel(new GridLayout(2, 3, 4, 4));
        buttons.add(action("New rule", () -> edit(null)));
        buttons.add(action("Edit", () -> { if (selected() != null) edit(selected()); }));
        buttons.add(action("Enable / disable", () -> {
            var row = selected();
            if (row == null) return;
            profile.rules.set(profile.rules.indexOf(row),
                    new Rule(row.id(), row.window(), row.text(), row.style(), !row.enabled()));
            changed.run();
        }));
        buttons.add(action("Move up", () -> move(-1)));
        buttons.add(action("Move down", () -> move(1)));
        buttons.add(action("Delete", () -> {
            var row = selected();
            if (row == null) return;
            String scope = row.window() == null ? "all consoles" : "this console";
            if (JOptionPane.showConfirmDialog(list, "Delete this rule from " + scope + "?",
                    "Delete text rule", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
            profile.removeRule(row);
            changed.run();
        }));
        body.add(buttons, BorderLayout.SOUTH);
        refresh();
        return body;
    }

    private Rule selected() {
        int i = list.getSelectedIndex();
        return i < 0 || i >= visible.size() ? null : visible.get(i);
    }

    private void select(UUID id) {
        for (int i = 0; i < visible.size(); i++) if (visible.get(i).id().equals(id)) {
            list.setSelectedIndex(i);
            list.ensureIndexIsVisible(i);
            return;
        }
    }

    void refresh() {
        if (updatePreview != null) updatePreview.run();
        Rule old = selected();
        visible = ConsoleText.applicable(profile.rules, layout.id);
        list.setListData(visible.stream().map(r ->
                (r.enabled() ? "" : "[Off] ") + (r.window() == null ? "All consoles" : "This console")
                        + "    •    " + r.text()).toArray(String[]::new));
        if (old != null) select(old.id());
    }

    private void move(int direction) {
        Rule row = selected();
        int next = list.getSelectedIndex() + direction;
        if (row == null || next < 0 || next >= visible.size()) return;
        Rule other = visible.get(next);
        if (!Objects.equals(row.window(), other.window())) return;
        Collections.swap(profile.rules, profile.rules.indexOf(row), profile.rules.indexOf(other));
        changed.run();
    }

    private static void onInput(JTextField field, Runnable run) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { run.run(); }
            public void removeUpdate(DocumentEvent e) { run.run(); }
            public void changedUpdate(DocumentEvent e) { run.run(); }
        });
    }

    private void edit(Rule original) {
        if (original == null && profile.rules.size() >= ConsoleText.MAX_RULES) {
            JOptionPane.showMessageDialog(list, "Remove an unused rule first. This profile has "
                    + ConsoleText.MAX_RULES + " rules.");
            return;
        }
        var body = section();
        body.setPreferredSize(new Dimension(480, 340));
        var upper = new JPanel(new GridLayout(2, 1, 0, 3));
        var term = new JTextField(original == null ? "" : original.text());
        upper.add(StyleFields.field("Match text", term));
        var local = new JCheckBox("This console", original == null || original.window() != null);
        var shared = new JCheckBox("All consoles", !local.isSelected());
        var enabled = new JCheckBox("Enabled", original == null || original.enabled());
        var scope = new ButtonGroup();
        scope.add(local); scope.add(shared);
        var checks = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        checks.add(local); checks.add(shared); checks.add(enabled);
        upper.add(checks);
        body.add(upper, BorderLayout.NORTH);
        var middle = new JPanel(new BorderLayout(0, 8));
        var fields = new StyleFields(original == null ? ConsoleText.INHERIT : original.style(), true);
        middle.add(fields, BorderLayout.NORTH);
        var preview = preview();
        var example = new JTextField();
        var sample = new JPanel(new BorderLayout(4, 4));
        sample.add(StyleFields.field("Try a line", example), BorderLayout.NORTH);
        sample.add(new JScrollPane(preview), BorderLayout.CENTER);
        middle.add(sample, BorderLayout.CENTER);
        body.add(middle, BorderLayout.CENTER);
        var message = new JLabel(" ");
        body.add(message, BorderLayout.SOUTH);

        UUID id = original == null ? UUID.randomUUID() : original.id();
        int index = original == null ? profile.rules.size() : profile.rules.indexOf(original);
        var candidate = new Rule[1];
        Runnable refresh = () -> {
            preview.setText("");
            candidate[0] = null;
            try {
                var next = new Rule(id, local.isSelected() ? layout.id : null, term.getText(), fields.value(), enabled.isSelected());
                if (next.style().equals(ConsoleText.INHERIT))
                    throw new IllegalArgumentException("Choose at least one font, size or color.");
                var trial = new ArrayList<>(profile.rules);
                if (original == null) trial.add(next); else trial.set(index, next);
                var renderer = new ConsoleText(profile.global, layout.style, trial, layout.id);
                String sampleText = example.getText();
                boolean conflict = renderer.append(preview.getStyledDocument(),
                        sampleText.substring(0, Math.min(sampleText.length(), 512)));
                message.setText(!next.enabled() ? "Disabled. Preview uses the remaining rules."
                        : conflict ? "Overlap in preview. This console wins, then list order per property."
                        : "Matches literal text in any letter case.");
                candidate[0] = next;
            } catch (IllegalArgumentException invalid) {
                message.setText(invalid.getMessage());
            }
        };
        Runnable resetExample = () -> {
            String word = term.getText();
            if (word.length() > ConsoleText.MAX_TEXT) { refresh.run(); return; }
            if (!word.isBlank()) {
                for (var other : visible) {
                    if (other != original && other.enabled() && other.text().length() > word.length()
                            && other.text().toLowerCase(Locale.ROOT).contains(word.toLowerCase(Locale.ROOT))) {
                        example.setText(other.text() + " / " + word);
                        return;
                    }
                }
            }
            example.setText(word.isBlank() ? EXAMPLE : "A " + word + " hit another " + word + " for 4.");
        };
        onInput(term, resetExample);
        onInput(example, refresh);
        fields.onChange(refresh);
        local.addActionListener(e -> refresh.run());
        shared.addActionListener(e -> refresh.run());
        enabled.addActionListener(e -> refresh.run());
        resetExample.run();
        while (JOptionPane.showConfirmDialog(list, body, original == null ? "New text rule" : "Edit text rule",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            if (candidate[0] == null) { Toolkit.getDefaultToolkit().beep(); continue; }
            if (original == null) profile.rules.add(candidate[0]); else profile.rules.set(index, candidate[0]);
            changed.run();
            select(id);
            return;
        }
    }
}
