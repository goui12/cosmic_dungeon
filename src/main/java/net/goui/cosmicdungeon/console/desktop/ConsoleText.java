package net.goui.cosmicdungeon.console.desktop;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.*;
import java.util.regex.Pattern;
import javax.swing.text.*;

/** The same literal matcher paints previews and incoming batches. It has no access to event history. */
final class ConsoleText {
    static final int MAX_RULES = 128, MAX_TEXT = 160;
    static final Style INHERIT = new Style("", 0, null);
    static final Style DEFAULT = new Style(Font.MONOSPACED, 13, new Color(0xe1e7e5));

    record Style(String family, int points, Color color) {
        Style {
            Objects.requireNonNull(family);
            if (family.length() > 256 || (points != 0 && (points < 6 || points > 96)))
                throw new IllegalArgumentException("Use a font size from 6 to 96 pt.");
        }

        Style over(Style lower) {
            return new Style(family.isEmpty() ? lower.family : family,
                    points == 0 ? lower.points : points, color == null ? lower.color : color);
        }

        boolean overlaps(Style other) {
            return (!family.isEmpty() && !other.family.isEmpty()) || (points > 0 && other.points > 0)
                    || (color != null && other.color != null);
        }
    }

    /** A null window means every window, including ones created later. */
    record Rule(UUID id, UUID window, String text, Style style, boolean enabled) {
        Rule {
            Objects.requireNonNull(id);
            Objects.requireNonNull(style);
            if (text.isBlank() || text.length() > MAX_TEXT || text.contains("\n") || text.contains("\r"))
                throw new IllegalArgumentException("Enter 1–" + MAX_TEXT + " characters on one line.");
        }
    }

    private record Match(Rule rule, Pattern pattern) {}
    interface Painter { void draw(int start, int end, Style style); }
    private final List<Match> matches;
    private final Style base;
    private final Map<Style, AttributeSet> cache = new HashMap<>();

    static List<Rule> applicable(List<Rule> rules, UUID window) {
        var ordered = new ArrayList<Rule>();
        for (Rule rule : rules) if (window.equals(rule.window)) ordered.add(rule);
        for (Rule rule : rules) if (rule.window == null) ordered.add(rule);
        return ordered;
    }

    ConsoleText(Style defaults, Style local, List<Rule> rules, UUID window) {
        base = local.over(defaults).over(DEFAULT);
        matches = applicable(rules, window).stream().filter(Rule::enabled)
                .map(r -> new Match(r, Pattern.compile(r.text,
                        Pattern.LITERAL | Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE))).toList();
    }

    /** Compose only matched characters. Unmatched batches are one insert regardless of line count. */
    boolean paint(String text, Painter painter) {
        Style[] characters = null;
        boolean conflict = false;
        for (var match : matches) {
            var matcher = match.pattern.matcher(text);
            Style style = match.rule.style;
            int search = 0, painted = 0;
            while (search < text.length() && matcher.find(search)) {
                if (characters == null) characters = new Style[text.length()];
                int start = Math.max(painted, matcher.start());
                painted = matcher.end();
                search = matcher.start() + 1;
                for (int i = start; i < matcher.end(); i++) {
                    var higher = characters[i];
                    if (higher == null) characters[i] = style;
                    else {
                        conflict |= higher.overlaps(style);
                        characters[i] = higher.over(style);
                    }
                }
            }
        }
        if (characters == null) {
            if (!text.isEmpty()) painter.draw(0, text.length(), base);
            return false;
        }
        int start = 0;
        for (int end = 1; end <= characters.length; end++) {
            if (end < characters.length && Objects.equals(characters[end], characters[start])) continue;
            Style selected = characters[start];
            painter.draw(start, end, selected == null ? base : selected.over(base));
            start = end;
        }
        return conflict;
    }

    // Resolve at paint time so copying a profile between machines never rewrites a missing name.
    private static final class Fonts {
        static final SortedSet<String> NAMES = names();
        private static SortedSet<String> names() {
            var names = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
            Collections.addAll(names, GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            return Collections.unmodifiableSortedSet(names);
        }
    }

    static SortedSet<String> families() { return Fonts.NAMES; }
    private AttributeSet attributes(Style style) {
        var known = cache.get(style);
        if (known != null) return known;
        var value = new SimpleAttributeSet();
        StyleConstants.setFontFamily(value, families().contains(style.family) ? style.family : Font.MONOSPACED);
        StyleConstants.setFontSize(value, style.points);
        StyleConstants.setForeground(value, style.color);
        if (cache.size() < 256) cache.put(style, value);
        return value;
    }

    boolean append(StyledDocument document, String text) {
        return paint(text, (start, end, style) -> {
            try { document.insertString(document.getLength(), text.substring(start, end), attributes(style)); }
            catch (BadLocationException unexpected) { throw new IllegalStateException(unexpected); }
        });
    }
}
