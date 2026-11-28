package net.goui.cosmicdungeon.client.video;

import net.minecraft.client.gui.GuiGraphics;

/** Client thread contract for the optional CosmicVideos mod. Opening and closing must not block the GUI. */
public interface IntroPlayback extends AutoCloseable {
    void render(GuiGraphics graphics, int width, int height);
    boolean finished();
    @Override void close();
}
