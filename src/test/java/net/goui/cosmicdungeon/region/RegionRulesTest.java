package net.goui.cosmicdungeon.region;

import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class RegionRulesTest {
    private final RegionRegistryData data = new RegionRegistryData();
    private RegionRegistryData.Region region(String name) { return data.get(name).orElseThrow(); }
    private void box(String id, int a, int b) {
        assertTrue(data.create(id, "minecraft:overworld", new BlockPos(a,a,a), new BlockPos(b,b,b)));
    }

    @Test void smallestEnclosingParentAndExistingLinksSurvivePartialOverlaps() {
        box("whole", -20, 20);
        data.setFlag("whole", "interact", "false");
        box("hall", 9, -9);
        box("side", -12, -5);
        box("room", -7, -4);
        assertEquals("whole", data.getParentName("side"));
        assertEquals("hall", data.getParentName("room"));
        assertTrue(data.create("other", "cosmicdungeon:dungeon_1", BlockPos.ZERO, new BlockPos(1,1,1)));
        assertNull(data.getParentName("other"));
        assertTrue(data.rule(region("other"), "interact").value());
        assertFalse(data.hasLocalFlag(region("room"), "interact"));
        assertEquals("whole", data.rule(region("room"), "interact").fromRegion());
        assertFalse(data.rule(region("room"), "interact").value());
        box("later", -8, 8);
        assertEquals("hall", data.getParentName("room"));
        assertEquals("room", data.effectiveRegionFromList(List.of(region("whole"),region("room"),region("hall"))).name());
        box("partial",19,23);
        assertNull(data.getParentName("partial"));
    }

    @Test void missingCopyNeverCreatesAndExistingCopyIsDetached() {
        assertFalse(data.createWithFlags("x","test",BlockPos.ZERO,BlockPos.ZERO,"x"));
        assertFalse(data.exists("x"));
        box("src",1,5);
        data.setFlag("src", "explode", "true");
        assertTrue(data.createWithFlags("copy","test",BlockPos.ZERO,BlockPos.ZERO,"src"));
        data.setFlag("src","explode","false");
        assertTrue(data.rule(region("copy"), "explode").value());
    }

    @Test void defaultsAndExplicitValuesResolveByOrigin() {
        box("parent", -3, 3);
        box("child", 0, 1);
        for (String key : List.of("containers","doors","redstone","spawners","explode","mobgrief","spread","burn")) {
            boolean expected = List.of("containers","doors","redstone","spawners").contains(key);
            assertEquals(expected, data.rule(region("child"),key).value());
            data.setFlag("parent",key,Boolean.toString(!expected));
            assertEquals(!expected, data.rule(region("child"),key).value());
            assertEquals("parent",data.rule(region("child"),key).fromRegion());
            data.setFlag("child",key,Boolean.toString(expected));
            assertEquals(expected, data.rule(region("child"),key).value());
            assertEquals("child",data.rule(region("child"),key).fromRegion());
            data.setFlag("child",key,null);
            data.setFlag("child","inherit.flags","false");
            assertEquals(expected, data.rule(region("child"),key).value());
            data.setFlag("child","inherit.flags",null);
        }
    }

    @Test void specificDenialWinsAgainstGeneralGrantsAndVanillaAllowlist() {
        box("parent", -3, 3);
        box("child", 0, 1);
        for (String scope : List.of("break", "place")) {
            data.setFlag("child", scope, "true");
            data.setFlag("parent",scope + ".ex.torch","false");
            assertFalse(data.blockRule(region("child"),scope,"torch",true));
            data.setFlag("child","inherit.exceptions","false");
            assertTrue(data.blockRule(region("child"),scope,"torch",true));
            data.setFlag("child","inherit.exceptions",null);
            data.setFlag("child",scope + ".ex.torch","true");
            assertTrue(data.blockRule(region("child"),scope,"torch",false));
            assertTrue(data.blockRule(region("child"),scope,null,false));
        }
    }
}
