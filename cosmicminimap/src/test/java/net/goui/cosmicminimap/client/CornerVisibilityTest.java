package net.goui.cosmicminimap.client;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CornerVisibilityTest {
    @TempDir Path config;

    @Test void startsHiddenAndKeepsEachAccountsChoice() {
        Path first = config.resolve("one.txt");
        Path second = config.resolve("two.txt");
        var setting = new CornerVisibility(first);
        assertFalse(setting.visible());
        setting.set(true);
        assertTrue(new CornerVisibility(first).visible());
        assertFalse(new CornerVisibility(second).visible());
        setting.set(false);
        assertFalse(new CornerVisibility(first).visible());
    }
}
