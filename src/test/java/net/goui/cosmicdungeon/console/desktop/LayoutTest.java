package net.goui.cosmicdungeon.console.desktop;

import java.nio.file.*;
import java.util.*;
import net.goui.cosmicdungeon.console.Feed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LayoutTest {
    @TempDir Path folder;

    @Test void routingHasDistinctBitsForEveryFeed(){
        assertTrue(Feed.values().length<=128);
        var union=Feed.Mask.EMPTY;
        for(var a:Feed.values()){
            var bit=Feed.Mask.of(a);
            assertFalse(bit.matches(union));
            assertTrue(bit.matches(bit));
            assertTrue(a.group>=0&&a.group<Feed.GROUPS.length);
            union=union.union(bit);
        }
        assertEquals(Feed.Mask.of(Feed.values()),union);
        assertFalse(union.matches(Feed.Mask.EMPTY));
    }
    @Test void repeatedHitsStaySeparateInEveryMatchingWindow(){
        var damage=Feed.Mask.of(Feed.HIT,Feed.CRITICAL);
        var crit=Feed.Mask.of(Feed.CRITICAL);
        var repairs=Feed.Mask.of(Feed.REPAIR);
        var hits=List.of(damage,damage,damage);
        assertEquals(3L,hits.stream().filter(damage::matches).count());
        assertEquals(3L,hits.stream().filter(crit::matches).count());
        assertEquals(0L,hits.stream().filter(repairs::matches).count());
    }
    @Test void fiveWindowsRestoreIndependentlyEvenWithSameTitle() throws Exception {
        var path=folder.resolve("player.windows");
        var views=new ArrayList<Layout>();
        for(int n=0;n<5;n++){
            var v=new Layout(n+1);v.name="Support ⚔";v.x=-800+n;v.monitor="screen 2";v.width=620+n;
            v.filters.clear();v.filters.add(Feed.values()[n]);v.filters.add(Feed.TIME);
            views.add(v);
        }
        Layout.write(path,views);
        var reopened=Layout.read(path);
        assertEquals(5,reopened.size());
        for(int i=0;i<5;i++){
            var expected=views.get(i);var actual=reopened.get(i);
            assertEquals(expected.id,actual.id);assertEquals(expected.name,actual.name);
            assertEquals(expected.filters,actual.filters);assertEquals(expected.x,actual.x);
            assertEquals(expected.monitor,actual.monitor);assertEquals(expected.width,actual.width);
        }
        reopened.get(2).name="New title";reopened.get(2).filters.clear();
        Layout.write(path,reopened.subList(1,5));
        var after=Layout.read(path);
        assertEquals(4,after.size());assertEquals(views.get(2).id,after.get(1).id);
        assertEquals("New title",after.get(1).name);assertTrue(after.get(1).filters.isEmpty());
        assertEquals(views.get(1).filters,after.get(0).filters);
        Layout.write(path,List.of());assertTrue(Layout.read(path).isEmpty());
    }
    @Test void ignoresUnknownFlagsAndMalformedOrDuplicateOpenEntries() throws Exception {
        var first=new Layout(1);var path=folder.resolve("prefs");
        Files.writeString(path,"open=bad,"+first.id+","+first.id+"\n"+first.id+".feeds=HIT,REMOVED\n"+first.id+".x=bad\n");
        var saved=Layout.read(path);
        assertEquals(1,saved.size());
        assertEquals(EnumSet.of(Feed.HIT),saved.getFirst().filters);
        assertEquals(64,saved.getFirst().x);
    }
}
