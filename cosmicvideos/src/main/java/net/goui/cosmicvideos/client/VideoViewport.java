package net.goui.cosmicvideos.client;

/** Center the complete picture on any GUI surface, including a non-square pixel source. */
record VideoViewport(int x, int y, int width, int height) {
    static VideoViewport fit(int screenWidth, int screenHeight, double displayAspect) {
        int width = Math.max(1, Math.min(screenWidth, (int) Math.round(screenHeight * displayAspect)));
        int height = Math.max(1, Math.min(screenHeight, (int) Math.round(screenWidth / displayAspect)));
        return new VideoViewport((screenWidth - width) / 2, (screenHeight - height) / 2, width, height);
    }
}
