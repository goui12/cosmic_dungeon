package net.goui.cosmicdungeon.console.desktop;

import java.awt.*;
import java.util.List;
import java.util.*;
import javax.swing.*;
import net.goui.cosmicdungeon.console.desktop.ConsoleText.Style;

/** Shared controls for defaults, window overrides and string rules. */
final class StyleFields extends JPanel {
    private static final String INHERIT = "Inherit";

    private record Swatch(String name, Color color) implements Icon {
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 14; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(color);
            g.fillRect(x, y + 1, 16, 12);
            g.setColor(Color.GRAY);
            g.drawRect(x, y + 1, 16, 12);
        }
        @Override public String toString() { return name; }
    }

    private static final List<Swatch> PALETTE = List.of(
            new Swatch("Console white", ConsoleText.DEFAULT.color()), new Swatch("White", Color.WHITE),
            new Swatch("Yellow", Color.YELLOW), new Swatch("Gold", new Color(0xffaa00)),
            new Swatch("Orange", Color.ORANGE), new Swatch("Red", new Color(0xff5555)),
            new Swatch("Pink", new Color(0xff99cc)), new Swatch("Magenta", new Color(0xff55ff)),
            new Swatch("Purple", new Color(0xc399ff)), new Swatch("Blue", new Color(0x729aff)),
            new Swatch("Aqua", new Color(0x55ffff)), new Swatch("Green", new Color(0x55ff55)),
            new Swatch("Teal", new Color(0x00aaaa)), new Swatch("Gray", Color.LIGHT_GRAY),
            new Swatch("Dark gray", Color.DARK_GRAY), new Swatch("Black", Color.BLACK));

    private final JComboBox<String> family = new JComboBox<>();
    private final JComboBox<String> size = new JComboBox<>();
    private final JComboBox<Swatch> color = new JComboBox<>();
    private final JLabel missing = new JLabel(" ");

    StyleFields(Style current, boolean allowInherit) {
        super(new BorderLayout(6, 4));
        if (allowInherit) {
            family.addItem(INHERIT);
            size.addItem(INHERIT);
            color.addItem(new Swatch(INHERIT, null));
        }
        var names = new TreeSet<String>(ConsoleText.families());
        if (!current.family().isEmpty()) names.add(current.family());
        for (String name : names) family.addItem(name);
        for (int i = 6; i <= 96; i++) size.addItem(i + " pt");
        for (Swatch swatch : PALETTE) color.addItem(swatch);
        if (!current.family().isEmpty())
            family.setSelectedItem(names.ceiling(current.family()));
        if (current.points() > 0) size.setSelectedItem(current.points() + " pt");
        if (current.color() != null) select(current.color());
        var renderer = new DefaultListCellRenderer();
        color.setRenderer((list, value, index, selected, focus) -> {
            renderer.getListCellRendererComponent(list, value, index, selected, focus);
            renderer.setIcon(value != null && value.color() != null ? value : null);
            return renderer;
        });
        var custom = new JButton("Custom…");
        custom.addActionListener(e -> {
            Color choice = JColorChooser.showDialog(this, "Choose text color", value().over(ConsoleText.DEFAULT).color());
            if (choice != null) select(choice);
        });
        var upper = new JPanel(new BorderLayout(6, 0));
        upper.add(field("Font family", family), BorderLayout.CENTER);
        upper.add(field("Point size", size), BorderLayout.EAST);
        var lower = new JPanel(new BorderLayout(6, 0));
        lower.add(field("Text color", color), BorderLayout.CENTER);
        lower.add(custom, BorderLayout.EAST);
        add(upper, BorderLayout.NORTH);
        add(lower, BorderLayout.CENTER);
        add(missing, BorderLayout.SOUTH);
        family.addActionListener(e -> hint());
        hint();
    }

    static JPanel field(String prompt, JComponent input) {
        var panel = new JPanel(new BorderLayout(4, 0));
        var label = new JLabel(prompt);
        label.setLabelFor(input);
        panel.add(label, BorderLayout.WEST);
        panel.add(input, BorderLayout.CENTER);
        return panel;
    }

    private void hint() {
        String name = value().family();
        missing.setText(!name.isEmpty() && !ConsoleText.families().contains(name)
                ? "Font unavailable here. Using Monospaced until installed." : " ");
    }

    private void select(Color choice) {
        for (int i = 0; i < color.getItemCount(); i++) {
            if (choice.equals(color.getItemAt(i).color())) { color.setSelectedIndex(i); return; }
        }
        var extra = new Swatch(String.format("#%06X", choice.getRGB() & 0xffffff), choice);
        // Only retain one custom entry, even after many preview changes.
        if (color.getItemAt(color.getItemCount() - 1).name().startsWith("#"))
            color.removeItemAt(color.getItemCount() - 1);
        color.addItem(extra);
        color.setSelectedItem(extra);
    }

    Style value() {
        String name = (String) family.getSelectedItem(), points = (String) size.getSelectedItem();
        return new Style(INHERIT.equals(name) ? "" : name, INHERIT.equals(points) ? 0 :
                Integer.parseInt(points.substring(0, points.indexOf(' '))), ((Swatch) color.getSelectedItem()).color());
    }

    void onChange(Runnable callback) {
        for (var input : List.of(family, size, color)) input.addActionListener(e -> callback.run());
    }
}
