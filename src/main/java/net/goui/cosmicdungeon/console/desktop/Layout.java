package net.goui.cosmicdungeon.console.desktop;

import net.goui.cosmicdungeon.console.Feed;
import net.goui.cosmicdungeon.console.desktop.ConsoleText.Rule;
import net.goui.cosmicdungeon.console.desktop.ConsoleText.Style;
import java.awt.Color;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Preferences only. The desktop is the sole writer of this account's .windows file. */
final class Layout {
    static final int MAX_WINDOWS = 32, MAX_SAVED = 64;
    private static final int MAX_BYTES = 1_048_576;
    final UUID id;
    final EnumSet<Feed> filters;
    final List<String> retired = new ArrayList<>();
    String name;
    int x, y, width = 560, height = 340;
    String monitor = "";
    Style style = ConsoleText.INHERIT;

    Layout(int number) {
        id = UUID.randomUUID();
        name = "Console " + number;
        x = y = 64 + 24 * (number % 8);
        filters = EnumSet.of(Feed.HIT, Feed.HURT, Feed.INCOMING, Feed.OUTGOING, Feed.KILL);
    }

    private Layout(UUID id, Properties p) {
        this.id = id;
        name = p.getProperty(id + ".name", "Console").strip();
        monitor = p.getProperty(id + ".monitor", "");
        x = number(p, "x", 64); y = number(p, "y", 64);
        width = number(p, "w", 560); height = number(p, "h", 340);
        filters = EnumSet.noneOf(Feed.class);
        for (String key : p.getProperty(id + ".feeds", "").split(",")) {
            try { filters.add(Feed.valueOf(key)); }
            catch (IllegalArgumentException unknown) { if (!key.isBlank()) retired.add(key); }
        }
        style = readStyle(p, id + ".");
    }

    private int number(Properties p, String suffix, int fallback) {
        try { return Integer.parseInt(p.getProperty(id + "." + suffix)); }
        catch (NumberFormatException invalid) { return fallback; }
    }

    private void store(Properties p) {
        String key = id + ".";
        p.setProperty(key + "name", name); p.setProperty(key + "monitor", monitor);
        p.setProperty(key + "x", "" + x); p.setProperty(key + "y", "" + y);
        p.setProperty(key + "w", "" + width); p.setProperty(key + "h", "" + height);
        var feeds = new ArrayList<>(filters.stream().map(Enum::name).toList());
        feeds.addAll(retired);
        p.setProperty(key + "feeds", String.join(",", feeds));
        writeStyle(p, key, style);
    }

    private static Style readStyle(Properties p, String key) {
        String color = p.getProperty(key + "color", "");
        return new Style(p.getProperty(key + "family", ""), Integer.parseInt(p.getProperty(key + "size", "0")),
                color.isBlank() ? null : Color.decode(color));
    }

    private static void writeStyle(Properties p, String key, Style value) {
        p.setProperty(key + "family", value.family());
        p.setProperty(key + "size", Integer.toString(value.points()));
        p.setProperty(key + "color", value.color() == null ? "" : String.format("#%06X", value.color().getRGB() & 0xffffff));
    }

    static List<Layout> read(Path path) throws IOException { return Profile.load(path).open; }
    static void write(Path path, List<Layout> layouts) throws IOException { new Profile().save(path, layouts); }

    static final class Profile {
        private final Properties original = new Properties();
        List<Layout> open = List.of();
        final List<Layout> closed = new ArrayList<>();
        final List<Rule> rules = new ArrayList<>();
        Style global = ConsoleText.DEFAULT;

        private List<Layout> layouts(String property, Set<UUID> seen) throws IOException {
            List<Layout> rows = new ArrayList<>();
            for (String key : original.getProperty(property, "").split(",")) {
                UUID id;
                try { id = UUID.fromString(key); }
                catch (IllegalArgumentException invalid) { continue; } // tolerate malformed legacy open entries
                if (!seen.add(id)) continue;
                if (seen.size() > MAX_SAVED || (property.equals("open") && rows.size() >= MAX_WINDOWS))
                    throw new IOException("Too many saved windows");
                rows.add(new Layout(id, original));
            }
            return List.copyOf(rows);
        }

        static Profile load(Path path) throws IOException {
            var profile = new Profile();
            if (!Files.isRegularFile(path)) return profile;
            if (Files.size(path) > MAX_BYTES) throw new IOException("Console profile is too large");
            var p = profile.original;
            try (var in = Files.newInputStream(path)) {
                p.load(in);
                // Version 1 is the existing unversioned layout with open UUIDs and feed names.
                if (!Set.of("1", "2").contains(p.getProperty("format", "1")))
                    throw new IOException("Unsupported console profile version");
                var seen = new HashSet<UUID>();
                profile.open = profile.layouts("open", seen);
                profile.closed.addAll(profile.layouts("closed", seen));
                profile.global = readStyle(p, "global.").over(ConsoleText.DEFAULT);
                var ruleIds = new HashSet<UUID>();
                for (String id : p.getProperty("rules", "").split(",")) {
                    if (id.isBlank()) continue;
                    String key = "rule." + id + ".";
                    String scope = p.getProperty(key + "window", "");
                    UUID ruleId = UUID.fromString(id);
                    if (!ruleIds.add(ruleId) || ruleIds.size() > ConsoleText.MAX_RULES)
                        throw new IOException("Invalid console rules list");
                    profile.rules.add(new Rule(ruleId, scope.isEmpty() ? null : UUID.fromString(scope),
                            p.getProperty(key + "text", ""), readStyle(p, key),
                            Boolean.parseBoolean(p.getProperty(key + "enabled", "true"))));
                }
            } catch (IllegalArgumentException invalid) {
                throw new IOException("Invalid console profile. Check the .bak copy.", invalid);
            }
            return profile;
        }

        void save(Path path, List<Layout> windows) throws IOException {
            if (windows.size() > MAX_WINDOWS || windows.size() + closed.size() > MAX_SAVED || rules.size() > ConsoleText.MAX_RULES)
                throw new IOException("Console profile limit reached");
            var p = new Properties();
            p.putAll(original); // preserve unknown fields, including future properties of retained entries
            p.setProperty("format", "2");
            p.setProperty("open", String.join(",", windows.stream().map(l -> l.id.toString()).toList()));
            p.setProperty("closed", String.join(",", closed.stream().map(l -> l.id.toString()).toList()));
            p.setProperty("rules", String.join(",", rules.stream().map(r -> r.id().toString()).toList()));
            writeStyle(p, "global.", global);
            windows.forEach(l -> l.store(p));
            closed.forEach(l -> l.store(p));
            for (Rule rule : rules) {
                String key = "rule." + rule.id() + ".";
                p.setProperty(key + "window", rule.window() == null ? "" : rule.window().toString());
                p.setProperty(key + "enabled", Boolean.toString(rule.enabled()));
                p.setProperty(key + "text", rule.text());
                writeStyle(p, key, rule.style());
            }
            if (p.equals(original) && Files.isRegularFile(path)) return;
            var bytes = new ByteArrayOutputStream();
            p.store(bytes, "Cosmic Console 2");
            if (bytes.size() > MAX_BYTES) throw new IOException("Console profile is too large");
            Files.createDirectories(path.getParent());
            if (Files.isRegularFile(path)) {
                if (Files.size(path) > MAX_BYTES) throw new IOException("Console profile is too large");
                var previous = Files.readAllBytes(path);
                atomic(path.resolveSibling(path.getFileName() + ".bak"), previous);
            }
            atomic(path, bytes.toByteArray());
            original.clear();
            original.putAll(p);
        }

        private static void atomic(Path path, byte[] contents) throws IOException {
            var stage = Files.createTempFile(path.getParent(), "console", ".tmp");
            try {
                Files.write(stage, contents);
                Files.move(stage, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally { Files.deleteIfExists(stage); }
        }

        void removeRule(Rule rule) {
            rules.remove(rule);
            original.keySet().removeIf(key -> key.toString().startsWith("rule." + rule.id() + "."));
        }

        void forget(Layout layout) {
            if (!closed.remove(layout)) return;
            for (Rule rule : List.copyOf(rules)) if (layout.id.equals(rule.window())) removeRule(rule);
            original.keySet().removeIf(key -> key.toString().startsWith(layout.id + "."));
        }
    }
}
