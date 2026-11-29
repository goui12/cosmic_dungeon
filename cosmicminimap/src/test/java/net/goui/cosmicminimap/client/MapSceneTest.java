package net.goui.cosmicminimap.client;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import static org.junit.jupiter.api.Assertions.*;

class MapSceneTest {
    @Test void roomsStayTransparentAndDiscoveredBordersMergeAcrossCells() {
        var map=new MapScene();
        var view=new MapProjection(0,0,125,90,false,1,0,4);
        map.put(0,0,0,(byte)1);
        map.put(1,0,0,(byte)1);
        map.put(1,0,1,(byte)0);
        map.put(0,-4,0,(byte)4);
        var lines=new ArrayList<MapScene.Line>();
        map.visit(view,0,true,lines::add);
        assertEquals(java.util.List.of(new MapScene.Line(0,0,0,2,0,0)),lines);
        lines.clear();
        map.visit(view,0,false,lines::add);
        assertEquals(java.util.List.of(new MapScene.Line(0,-4,1,1,-4,1)),lines);
        map.put(1,0,0,(byte)0);
        lines.clear();
        map.visit(view,0,true,lines::add);
        assertEquals(java.util.List.of(new MapScene.Line(0,0,0,1,0,0)),lines);
    }

    @Test void ovalClipNorthAndAscendingStairMatchBothViews() {
        var view=new MapProjection(2,2,100,50,true,0,0,4);
        assertTrue(view.contains(52,27));
        assertFalse(view.contains(3,3));
        assertTrue(view.py(-1,0)<view.py(0,0));
        var map=new MapScene();
        map.put(0,3,0,(byte)32);
        var lines=new ArrayList<MapScene.Line>();
        map.visit(view,3,true,lines::add);
        assertEquals(5,lines.size());
        assertTrue(lines.stream().anyMatch(s->s.y1()==2 && s.y2()==3 && s.x2()>s.x1()));
    }
}
