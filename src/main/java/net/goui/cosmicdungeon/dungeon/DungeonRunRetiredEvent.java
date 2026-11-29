package net.goui.cosmicdungeon.dungeon;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.Event;

/** A physical run's registry removal has been durably committed. */
public final class DungeonRunRetiredEvent extends Event {
    private final MinecraftServer server;
    private final long runId;
    public DungeonRunRetiredEvent(MinecraftServer server, long runId) { this.server = server; this.runId = runId; }
    public MinecraftServer server() { return server; }
    public long runId() { return runId; }
}
