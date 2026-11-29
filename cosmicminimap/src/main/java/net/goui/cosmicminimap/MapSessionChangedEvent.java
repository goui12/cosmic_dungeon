package net.goui.cosmicminimap;

import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** On the server thread, after the client has been sent its new map context. */
public final class MapSessionChangedEvent extends Event {
    private final ServerPlayer player;
    private final Optional<MapContext> previous;
    private final Optional<MapContext> current;
    MapSessionChangedEvent(ServerPlayer player, MapContext previous, MapContext current) {
        this.player = player;
        this.previous = Optional.ofNullable(previous);
        this.current = Optional.ofNullable(current);
    }
    public ServerPlayer player() { return player; }
    public Optional<MapContext> previous() { return previous; }
    public Optional<MapContext> current() { return current; }
}
