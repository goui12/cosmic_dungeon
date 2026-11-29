package net.goui.cosmicdungeon.dungeon;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/** Posted on the server game bus immediately after the committed dungeon-entry chat message. */
public final class DungeonMapEntryEvent extends Event {
    private final ServerPlayer player;
    public DungeonMapEntryEvent(ServerPlayer player) { this.player = player; }
    public ServerPlayer player() { return player; }
}
