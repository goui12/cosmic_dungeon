package net.goui.cosmicminimap.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.goui.cosmicminimap.MapContext;
import net.goui.cosmicminimap.client.PartyMarkers.Marker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PartyMarkersTest {
    private static final MapContext RUN = new MapContext(1,"d1","slot1","template");
    private static final MapContext NEXT = new MapContext(2,"d1","slot1","template");
    private static final Marker PLAYER = new Marker(new UUID(0,1),false,4.5,7,12);
    private static final Marker HIRE = new Marker(new UUID(0,2),true,12,11,-5);
    @AfterEach void clear() { PartyMarkers.reset(null); }

    @Test void playerAndMercenaryPreferencesAreIndependentAndSelfNeverGetsADot() {
        var self = new UUID(0,9);
        for (boolean players : List.of(true,false)) for (boolean mercenaries : List.of(true,false)) {
            assertEquals(players,PLAYER.visible(self,players,mercenaries));
            assertEquals(mercenaries,HIRE.visible(self,players,mercenaries));
            assertFalse(PLAYER.visible(PLAYER.entityId(),players,mercenaries));
        }
    }

    @Test void fullSnapshotsRemoveLeaversRejectStaleContextAndResetOnRespawnAndLogout() {
        var roster = new ArrayList<>(List.of(PLAYER,HIRE));
        PartyMarkers.reset(RUN);
        PartyMarkers.replace(1,"slot1",roster,0);
        roster.clear();
        assertEquals(List.of(PLAYER,HIRE),PartyMarkers.current(RUN,1));
        PartyMarkers.replace(1,"slot1",List.of(PLAYER),2);
        PartyMarkers.replace(1,"slot2",List.of(HIRE),3);
        assertEquals(List.of(PLAYER),PartyMarkers.current(RUN,4));
        assertTrue(PartyMarkers.current(NEXT,4).isEmpty());
        PartyMarkers.reset(RUN);
        assertTrue(PartyMarkers.current(RUN,4).isEmpty());
        PartyMarkers.reset(NEXT);
        PartyMarkers.replace(1,"slot1",List.of(PLAYER),5);
        assertTrue(PartyMarkers.current(NEXT,5).isEmpty());
        PartyMarkers.replace(2,"slot1",List.of(HIRE),6);
        PartyMarkers.replace(2,"slot1",List.of(),7);
        assertTrue(PartyMarkers.current(NEXT,7).isEmpty());
        PartyMarkers.reset(null);
        PartyMarkers.replace(2,"slot1",List.of(HIRE),8);
        assertTrue(PartyMarkers.current(NEXT,8).isEmpty());
    }

    @Test void expiredOrMalformedSnapshotsCannotLeaveGhosts() {
        PartyMarkers.reset(RUN);
        PartyMarkers.replace(1,"slot1",List.of(PLAYER),0);
        long expiry = PartyMarkers.EXPIRY_NANOS;
        assertEquals(List.of(PLAYER),PartyMarkers.current(RUN,expiry-1));
        assertTrue(PartyMarkers.current(RUN,expiry).isEmpty());
        for (var bad : List.of(List.of(HIRE,HIRE),List.of(new Marker(HIRE.entityId(),true,0,0,Double.NaN)))) {
            PartyMarkers.replace(1,"slot1",List.of(PLAYER),expiry);
            PartyMarkers.replace(1,"slot1",bad,expiry+1);
            assertTrue(PartyMarkers.current(RUN,expiry+1).isEmpty());
        }
    }

    @Test void projectionIncludesHeightAndEveryPixelStaysInsideTheMapMask() {
        for (boolean round : List.of(false,true)) for (int width : List.of(24,65,128)) {
            var p = new MapProjection(17,9,width,49,round,4,MapProjection.vertical(12,7),2);
            var dots = new ArrayList<String>();
            PartyMarkers.Pixels check = (left,right,y,color) -> {
                for (int x=left;x<=right;x++) {
                    assertTrue(p.contains(x,y));
                    dots.add(x+","+y);
                }
            };
            PartyMarkers.draw(PLAYER,p,check);
            assertTrue(dots.contains((17+width/2+1)+","+(9+49/2)));
            dots.clear();
            PartyMarkers.draw(new Marker(HIRE.entityId(),true,4-width/4,7,12),p,check);
            assertFalse(dots.isEmpty());
            dots.clear();
            PartyMarkers.draw(new Marker(HIRE.entityId(),true,4,7,1000),p,check);
            assertTrue(dots.isEmpty());
            PartyMarkers.draw(new Marker(HIRE.entityId(),true,4-width/4,7,12-23/1.72),p,check);
            assertEquals(round,dots.isEmpty());
        }
    }
}
