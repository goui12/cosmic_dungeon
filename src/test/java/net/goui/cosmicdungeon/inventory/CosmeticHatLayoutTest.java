package net.goui.cosmicdungeon.inventory;

import java.util.List;
import net.goui.cosmicdungeon.client.screen.InventoryEffectsLayout;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class CosmeticHatLayoutTest {
    @Test void survivalAndExpandedHatLeaveClearEdgesAroundTheEntireHitTarget() {
        for (int[] size : new int[][] {{320, 240}, {427, 241}, {640, 360}, {854, 480}}) {
            for (int height : new int[] {166, 184}) {
                int left = (size[0] - 176) / 2, top = (size[1] - height) / 2;
                // Include the one-pixel frame and native hover margin around the 16x16 icon.
                var hat = new Rect(left + CosmeticHat.SLOT_X - 1, top + CosmeticHat.SLOT_Y - 1, 18, 18);
                var effects = InventoryEffectsLayout.of(left, top, 4).row();
                var preview = new Rect(left + 22, top + 2, 56, 80); // larger of the two previews
                assertTrue(hat.x() > preview.right(), "Keep a gap beside the avatar");
                assertTrue(hat.right() < effects.x(), "Keep a gap beside the effects");
                assertEquals(effects.y() + effects.height() / 2, hat.y() + hat.height() / 2);
                for (var area : List.of(
                        new Rect(left + 7, top + 7, 18, 72),   // armor
                        new Rect(left + 76, top + 61, 19, 18), // union of both offhand frames
                        new Rect(left + 96, top + 3, 77, 17),  // guide and title
                        new Rect(left + 98, top + 49, 73, 20), // Resurrect
                        new Rect(left + 7, top + 83, 162, height - 83))) { // all storage rows
                    assertFalse(hat.intersects(area), () -> hat + " covers " + area);
                }
            }
        }
    }
}
