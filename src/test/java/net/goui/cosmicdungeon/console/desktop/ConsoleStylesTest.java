package net.goui.cosmicdungeon.console.desktop;

import java.awt.Color;
import java.awt.Font;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;
import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.StyleConstants;
import net.goui.cosmicdungeon.console.Feed;
import net.goui.cosmicdungeon.console.desktop.ConsoleText.Rule;
import net.goui.cosmicdungeon.console.desktop.ConsoleText.Style;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ConsoleStylesTest {
    @TempDir Path folder;

    private static Rule rule(UUID scope, String term, Style style) {
        return new Rule(UUID.randomUUID(), scope, term, style, true);
    }

    @Test void repeatedCaseInsensitiveMatchesRespectPriorityPerProperty() {
        var id = UUID.randomUUID();
        var global = new Style("Dialog", 15, Color.GRAY);
        var local = new Style("Serif", 0, null);
        var all = rule(null, "blaze", new Style("", 12, Color.YELLOW));
        var own = rule(id, "BLAZE", new Style("", 0, Color.GREEN));
        var later = rule(id, "laze", new Style("", 0, Color.BLUE));
        var off = new Rule(UUID.randomUUID(), id, "hit", new Style("", 90, null), false);
        var rules = List.of(all, own, later, off);
        var text = "A Blaze hit another bLaZe for 4.";
        var painter = new ConsoleText(global, local, rules, id);
        assertTrue(painter.paint(text, (start, end, style) -> {
            assertEquals("Serif", style.family());
            boolean match = text.substring(start, end).equalsIgnoreCase("blaze");
            assertEquals(match ? 12 : 15, style.points());
            assertEquals(match ? Color.GREEN : Color.GRAY, style.color());
        }));
        var future = new ConsoleText(global, ConsoleText.INHERIT, rules, UUID.randomUUID());
        var spans = new java.util.ArrayList<String>();
        assertFalse(future.paint(text, (start, end, style) -> {
            if (Color.YELLOW.equals(style.color())) spans.add(text.substring(start, end));
            else assertEquals(global, style);
        }));
        assertEquals(List.of("Blaze", "bLaZe"), spans);
    }

    @Test void literalsAreNotRegexAndEveryAppendLeavesEarlierLinesUntouched() throws Exception {
        var field = new Style("Missing Font 12348765", 16, Color.GREEN);
        var text = new ConsoleText(ConsoleText.DEFAULT, ConsoleText.INHERIT,
                List.of(rule(null, "B.+", field)), UUID.randomUUID());
        var doc = new DefaultStyledDocument();
        text.append(doc, "Blaze\n");
        var first = doc.getCharacterElement(0).getAttributes().copyAttributes();
        text.append(doc, "B.+\n");
        assertEquals("Blaze\nB.+\n", doc.getText(0, doc.getLength()));
        assertEquals(ConsoleText.DEFAULT.color(), StyleConstants.getForeground(first));
        assertEquals(first, doc.getCharacterElement(0).getAttributes().copyAttributes());
        var second = doc.getCharacterElement(6).getAttributes();
        assertEquals(Color.GREEN, StyleConstants.getForeground(second));
        assertEquals(Font.MONOSPACED, StyleConstants.getFontFamily(second));
        assertEquals(16, StyleConstants.getFontSize(second));
    }

    @Test void migrationBackupCloseRenameAndRestoreRetainIdentityAndFilters() throws Exception {
        Path file = folder.resolve("demo.windows");
        var id = UUID.randomUUID();
        String legacy = "open=" + id + "\n" + id + ".name=Old\n" + id + ".feeds=HIT,TIME\nextra=keep\n";
        Files.writeString(file, legacy);
        var p = Layout.Profile.load(file);
        assertEquals(ConsoleText.DEFAULT, p.global);
        var window = p.open.getFirst();
        assertEquals(ConsoleText.INHERIT, window.style);
        window.name = "New";
        window.style = new Style("Unavailable locally", 16, null);
        p.global = new Style("Dialog", 14, Color.WHITE);
        p.rules.add(rule(id, "blaze", new Style("", 12, Color.YELLOW)));
        p.rules.add(rule(null, "⚔", new Style("Serif", 0, Color.RED)));
        p.closed.add(window);
        p.save(file, List.of());
        assertEquals(legacy, Files.readString(folder.resolve("demo.windows.bak")));
        assertTrue(Files.readString(file).contains("extra=keep"));
        var copy = folder.resolve("moved.windows");
        Files.copy(file, copy);
        var moved = Layout.Profile.load(copy);
        assertTrue(moved.open.isEmpty());
        var restored = moved.closed.removeFirst();
        moved.save(copy, List.of(restored));
        var check = Layout.Profile.load(copy);
        assertEquals(p.global, check.global);
        assertEquals(p.rules, check.rules);
        assertEquals(window.style, check.open.getFirst().style);
        assertEquals(id, check.open.getFirst().id);
        assertEquals("New", check.open.getFirst().name);
        assertEquals(java.util.EnumSet.of(Feed.HIT, Feed.TIME), check.open.getFirst().filters);
    }

    @Test void unsupportedVersionsAndInvalidRulesFailWithoutChangingOriginal() throws Exception {
        var path = folder.resolve("future.windows");
        for (String invalid : List.of("format=9\n", "format=2\nrules=broken\n", "global.size=300\n")) {
            Files.writeString(path, invalid);
            assertThrows(java.io.IOException.class, () -> Layout.Profile.load(path));
            assertEquals(invalid, Files.readString(path));
        }
    }
}
