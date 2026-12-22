package net.goui.cosmicdungeon.console.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.goui.cosmicdungeon.console.ConsoleWire.Line;

/** Retain the actual chat component and HUD destination until output is confirmed. */
final class NoticeDelivery {
    private final Map<Long, Line> pending = new LinkedHashMap<>();
    private final Consumer<Line> fallback;

    NoticeDelivery(Consumer<Line> fallback) { this.fallback = fallback; }

    boolean deliver(Line line, Predicate<Line> destination) {
        boolean notice = line.original().isPresent();
        if (destination == null || (notice && pending.size() >= 2048) || !destination.test(line)) {
            if (notice) fallback.accept(line);
            return false;
        }
        if (notice) pending.put(line.sequence(), line);
        return true;
    }

    void acknowledge(long sequence, boolean accepted) {
        Line line = pending.remove(sequence);
        if (line != null && !accepted) fallback.accept(line);
    }

    void restore() {
        pending.values().forEach(fallback);
        pending.clear();
    }

    void disconnect() { pending.clear(); }
}
