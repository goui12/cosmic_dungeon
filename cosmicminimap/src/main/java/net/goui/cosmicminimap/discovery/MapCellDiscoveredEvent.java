package net.goui.cosmicminimap.discovery;

import net.goui.cosmicminimap.MapContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Posted once when this player first uncovers a walkable cell in this run and physical dimension. */
public final class MapCellDiscoveredEvent extends Event {
    private final ServerPlayer player;
    private final MapContext context;
    private final BlockPos position;

    MapCellDiscoveredEvent(ServerPlayer player, MapContext context, BlockPos position) {
        this.player = player;
        this.context = context;
        this.position = position.immutable();
    }

    public ServerPlayer player() { return player; }
    public MapContext context() { return context; }
    public BlockPos position() { return position; }
}
