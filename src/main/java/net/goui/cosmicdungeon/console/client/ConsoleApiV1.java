package net.goui.cosmicdungeon.console.client;

import net.goui.cosmicdungeon.console.ConsoleWire.Line;
import net.goui.cosmicdungeon.console.Feed;
import net.minecraft.client.gui.screens.Screen;

/**
 * Client extension point, version 1. Register during client mod construction.
 * All subsequent calls run on the game thread. A true offer takes responsibility
 * for a notice until acknowledge or closed. Never block waiting for an output device.
 * Feed bits and saved names are append-only throughout this API version.
 */
public interface ConsoleApiV1 {
    void open();
    void settings(Screen parent);
    boolean offer(Line line);
    void clear();
    void stop();

    static void register(ConsoleApiV1 provider) { ConsoleClient.register(provider); }
    static void select(Feed.Mask selection) { ConsoleClient.select(selection); }
    static void acknowledge(long sequence, boolean accepted) { ConsoleClient.acknowledge(sequence, accepted); }
    static void closed() { ConsoleClient.closed(); }
    static boolean mobAuras() { return ConsoleClient.showMobParticles(); }
    static void mobAuras(boolean enabled) { ConsoleClient.particles(enabled); }
}
