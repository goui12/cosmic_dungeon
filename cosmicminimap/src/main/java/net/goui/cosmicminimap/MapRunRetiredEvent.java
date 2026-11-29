package net.goui.cosmicminimap;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.Event;

public final class MapRunRetiredEvent extends Event {
    private final MinecraftServer server;
    private final long runId;
    MapRunRetiredEvent(MinecraftServer server, long runId) { this.server = server; this.runId = runId; }
    public MinecraftServer server() { return server; }
    public long runId() { return runId; }
}
