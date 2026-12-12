package net.goui.cosmicminimap.client.layout;

import java.nio.file.Path;
import java.util.List;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class MapLayoutTest {
    private static final Rect EMPTY=new Rect(0,0,0,0);

    @Test void allHandlesResizeTheirOwnAxesAndClampToTheScreen() {
        Rect map=new Rect(80,60,100,90);
        for(int x=-1;x<=1;x++) for(int y=-1;y<=1;y++) {
            var handle=new MapLayout.Handle(x,y);
            double mx=x<0?80:x>0?180:130, my=y<0?60:y>0?150:105;
            assertEquals(handle,MapLayout.hit(map,mx,my,3));
            var next=MapLayout.drag(map,handle,7,5,360,240);
            if(handle.move()) assertEquals(new Rect(87,65,100,90),next);
            else {
                assertEquals(map.width()+7*x,next.width());assertEquals(map.height()+5*y,next.height());
                if(x<0) assertEquals(map.right(),next.right()); else assertEquals(map.x(),next.x());
                if(y<0) assertEquals(map.bottom(),next.bottom()); else assertEquals(map.y(),next.y());
            }
        }
        assertNull(MapLayout.hit(map,42,32,4));
        assertEquals(new Rect(0,150,100,90),
                MapLayout.drag(map,new MapLayout.Handle(0,0),-900,700,360,240));
    }

    @Test void closestEdgeWinsAndFullScreenProposalsCanBeRejected() {
        Rect map=new Rect(0,0,90,70), group=new Rect(20,10,60,40), skills=new Rect(200,80,56,36);
        var placed=MapLayout.fit(map,group,skills,EMPTY,320,200);
        assertNotNull(placed);
        assertEquals(new Rect(20,70,60,40),placed.group());
        assertEquals(skills,placed.skills());
        assertNull(MapLayout.fit(new Rect(0,0,320,200),group,skills,EMPTY,320,200));
        Rect alternate=new Rect(60,50,30,30);
        var shifted=MapLayout.nearest(alternate,160,100,List.of(map,new Rect(70,80,50,20)));
        assertNotNull(shifted);
        assertFalse(MapLayout.overlaps(shifted,map));
    }

    @Test void constrainedLayoutClearsBothPanelsAndBrewerPaletteAcrossScales() {
        for(int width:new int[]{320,430,854}) {
            int h=width*9/16;
            Rect map=new Rect(15,8,100,69),group=new Rect(8,8,137,61),skills=new Rect(12,17,75,53);
            Rect palette=new Rect(width-64,12,64,99);
            var result=MapLayout.fit(map,group,skills,palette,width,h);
            assertNotNull(result);
            for(Rect r:List.of(result.map(),result.group(),result.skills())) {
                assertTrue(r.x()>=0 && r.y()>=0 && r.right()<=width && r.bottom()<=h);
            }
            assertFalse(MapLayout.overlaps(map,result.group()));assertFalse(MapLayout.overlaps(map,result.skills()));
            assertFalse(MapLayout.overlaps(result.group(),result.skills()));assertFalse(MapLayout.overlaps(palette,result.skills()));
        }
    }

    @Test void appliedOvalAndGroupRoundTripWithoutOverwritingUntilSave(@TempDir Path folder) throws Exception {
        Rect oval=new Rect(60,30,128,80),group=new Rect(4,118,100,40),skills=new Rect(190,12,60,40);
        var original=new MapLayout.Panels(oval,group,skills);
        var saved=SavedMapLayout.capture(original,320,180,true);
        Path path=folder.resolve("layout.properties");new SavedMapLayout.Preferences(saved,true).save(path);
        // Moving a local draft has no write effects until a later Apply.
        MapLayout.drag(oval,new MapLayout.Handle(0,0),56,3,320,180);
        var prefs=SavedMapLayout.Preferences.read(path);
        assertEquals(Boolean.TRUE,prefs.visible());
        var loaded=prefs.layout();
        assertEquals(saved,loaded);
        var view=loaded.map(320,180);
        assertTrue(view.round());assertEquals(128,view.width());assertEquals(80,view.height());
        assertEquals(oval.x(),view.x());assertEquals(oval.y(),view.y());
        assertEquals(group,loaded.group(group,320,180));
    }

    @Test void legacyOptOutSurvivesMarkerChoicesAndMissingLayout(@TempDir Path folder) throws Exception {
        Path path=folder.resolve("layout.properties");
        var fresh=SavedMapLayout.Preferences.read(path);
        assertNull(fresh.visible());
        assertTrue(fresh.players() && fresh.mercenaries());
        java.nio.file.Files.writeString(path,"version=1\nvisible=false\nextra=keep\n");
        var legacy=SavedMapLayout.Preferences.read(path);
        assertFalse(legacy.visible());
        assertTrue(legacy.players() && legacy.mercenaries());
        for(boolean players : new boolean[]{true,false}) for(boolean hires : new boolean[]{true,false}) {
            var prefs=new SavedMapLayout.Preferences(null,legacy.visible(),players,hires);
            prefs.save(path);
            assertEquals(prefs,SavedMapLayout.Preferences.read(path));
            assertTrue(java.nio.file.Files.readString(path).contains("extra=keep"));
        }
    }

    @Test void unknownLayoutsAndInvalidFlagsStayUnreadable(@TempDir Path folder) throws Exception {
        Path path=folder.resolve("layout.properties");
        for(String contents : List.of("version=2\nvisible=false","version=1\nplayerDots=yes",
                "version=1\nmercenaryDots=TRUE","version=1\nvisible=\\uXXXX")) {
            java.nio.file.Files.writeString(path,contents);
            assertThrows(java.io.IOException.class,()->SavedMapLayout.Preferences.read(path));
            assertEquals(contents,java.nio.file.Files.readString(path));
        }
    }
}
