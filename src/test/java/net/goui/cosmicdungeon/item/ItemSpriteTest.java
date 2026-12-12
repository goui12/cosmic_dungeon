package net.goui.cosmicdungeon.item;

import java.util.HashSet;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ItemSpriteTest {
    private static final String ROOT = "/assets/cosmicdungeon/";

    @Test void generatedArrowPreservesEveryTexel() throws Exception {
        var art = ImageIO.read(getClass().getResource(ROOT+"artwork/high_velocity_arrow.png"));
        var atlas = ImageIO.read(getClass().getResource(ROOT+"textures/item/high_velocity_arrow.png"));
        assertEquals(0, atlas.getWidth()%16);
        assertEquals(0, atlas.getHeight()%16);
        assertEquals(art.getWidth()*4, atlas.getWidth());
        assertEquals(art.getHeight()*4, atlas.getHeight());
        for (int y=0;y<atlas.getHeight();y++)
            for (int x=0;x<atlas.getWidth();x++) assertEquals(art.getRGB(x/4,y/4), atlas.getRGB(x,y));
    }

    @Test void retainedModelsHaveDistinctTransparentSprites() throws Exception {
        var seen = new HashSet<Integer>();
        for (String id : new String[]{"arrow_of_writ","standard_of_the_initiate_judge","standard_of_the_nascent_judge",
                "standard_of_the_abyssal_judge","abyssal_mace"}) {
            assertNotNull(getClass().getResource(ROOT+"items/"+id+".json"));
            assertNotNull(getClass().getResource(ROOT+"models/item/"+id+".json"));
            var icon = ImageIO.read(getClass().getResource(ROOT+"textures/item/"+id+".png"));
            int w=icon.getWidth(), h=icon.getHeight();
            assertEquals(0, w%16);
            assertEquals(0, h%16);
            int[] pixels = icon.getRGB(0,0,w,h,null,0,w);
            assertTrue(seen.add(java.util.Arrays.hashCode(pixels)));
            assertTrue(java.util.Arrays.stream(pixels).anyMatch(c -> c >>> 24 == 0));
            assertTrue(java.util.Arrays.stream(pixels).anyMatch(c -> c >>> 24 == 255));
        }
    }
}
