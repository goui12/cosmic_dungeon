package net.goui.cosmicminimap.client;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CornerVisibilityTest {
    @TempDir Path config;

    @Test void startsVisibleAndKeepsEachAccountsChoice() {
        Path first = config.resolve("one.txt");
        Path second = config.resolve("two.txt");
        var setting = new CornerVisibility(first);
        assertTrue(setting.visible());
        assertFalse(java.nio.file.Files.exists(first));
        setting.set(false);
        assertFalse(new CornerVisibility(first).visible());
        assertTrue(new CornerVisibility(second).visible());
        setting.set(true);
        assertTrue(new CornerVisibility(first).visible());
    }
}
