package net.goui.cosmicdungeon.client.screen.settings;

import java.util.Objects;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Client-side extension point implemented by the separately packaged map. */
public final class MinimapSettingsEntry {
    private static Function<Screen, Screen> factory;
    private MinimapSettingsEntry() {}
    public static void register(Function<Screen, Screen> opener) { factory = Objects.requireNonNull(opener); }
    static boolean available() { return factory != null; }
    static void open(Screen parent) { Minecraft.getInstance().setScreen(factory.apply(parent)); }
}
