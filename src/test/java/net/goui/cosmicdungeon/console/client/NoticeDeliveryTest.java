package net.goui.cosmicdungeon.console.client;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.goui.cosmicdungeon.console.ConsoleWire.Line;
import net.goui.cosmicdungeon.console.Feed;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class NoticeDeliveryTest {
    private final List<Line> restored = new ArrayList<>();
    private final NoticeDelivery output = new NoticeDelivery(restored::add);
    private static Line notice(long id, boolean hud) {
        return new Line(Feed.Mask.of(Feed.HIT), id, 0, "text",
                Optional.of(Component.literal("original " + id)), hud);
    }

    @Test void absentOrBusyKeepsTheOriginalChatAndHudDestinations() {
        var chat = notice(1, false);
        var hud = notice(2, true);
        assertFalse(output.deliver(chat, null));
        assertFalse(output.deliver(hud, line -> false));
        assertEquals(List.of(chat, hud), restored);
        assertSame(chat.original().get(), restored.getFirst().original().get());
        assertTrue(restored.getLast().overlay());
    }

    @Test void acknowledgementsAndCrashRestoreOnlyUndeliveredNoticesOnce() {
        var accepted = notice(1, false);
        var refused = notice(2, true);
        var interrupted = notice(3, false);
        for (var item : List.of(accepted, refused, interrupted)) assertTrue(output.deliver(item, l -> true));
        assertTrue(restored.isEmpty());
        output.acknowledge(1, true);
        output.acknowledge(2, false);
        output.restore();
        output.acknowledge(3, false);
        output.restore();
        assertEquals(List.of(refused, interrupted), restored);
    }

    @Test void disconnectDoesNotLeakNoticesToAnotherSession() {
        output.deliver(notice(1, true), l -> true);
        output.disconnect();
        output.restore();
        output.deliver(new Line(Feed.Mask.EMPTY, 2, 0, "log only", Optional.empty(), false), null);
        assertTrue(restored.isEmpty());
    }

    @Test void boundedQueueFallsBackAndRecovers() {
        for (int i = 1; i <= 2048; ++i) assertTrue(output.deliver(notice(i,false), l -> true));
        assertFalse(output.deliver(notice(2049,true), l -> fail("Queue is full")));
        assertEquals(2049, restored.getFirst().sequence());
        output.acknowledge(1,true);
        assertTrue(output.deliver(notice(2050,false), l -> true));
    }

    @Test void switchingAurasWithoutAddonKeepsExistingPerformanceProfile(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("player.properties");
        Files.writeString(file,"quality=LOW\nparticles=true\ncustom=keep\n");
        MobAuras.save(file, false);
        var props = new Properties();
        try (var in = Files.newInputStream(file)) { props.load(in); }
        assertEquals("LOW", props.getProperty("quality"));
        assertEquals("false", props.getProperty("particles"));
        assertEquals("keep", props.getProperty("custom"));
    }
}
