package net.goui.cosmicminimap.client;

import java.util.Optional;
import net.goui.cosmicminimap.MapContext;
import net.neoforged.bus.api.Event;

public final class MapClientContextEvent extends Event {
    private final Optional<MapContext> previous;
    private final Optional<MapContext> current;
    MapClientContextEvent(Optional<MapContext> previous, Optional<MapContext> current) {
        this.previous = previous;
        this.current = current;
    }
    public Optional<MapContext> previous() { return previous; }
    public Optional<MapContext> current() { return current; }
}
