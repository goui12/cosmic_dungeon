package net.goui.cosmicminimap.client;

import java.util.Objects;
import java.util.function.BiFunction;

/** Bounds are in scaled GUI coordinates. The layout editor supplies the active placement. */
public record MapViewport(int x, int y, int width, int height, boolean round) {
    private static BiFunction<Integer, Integer, MapViewport> layout = MapViewport::defaultHud;
    public static void install(BiFunction<Integer, Integer, MapViewport> provider) {
        layout = Objects.requireNonNull(provider);
    }
    public static MapViewport hud(int width, int height) { return layout.apply(width, height); }
    private static MapViewport defaultHud(int width, int height) {
        int size = Math.max(1, Math.min(128, Math.min(width, height) / 3));
        return new MapViewport(Math.max(0, width - size - 8), Math.min(8, height - size), size, size, false);
    }
}
