package net.goui.cosmicvideos.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.FilterMode;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.system.MemoryUtil;

/** The decoder publishes into one reusable image. Only the GUI thread touches GPU resources. */
final class IntroTexture implements AutoCloseable {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cosmicvideos", "intro");
    private NativeImage pixels;
    private DynamicTexture texture;
    private double displayAspect;
    private boolean changed;
    private boolean closed;

    synchronized void accept(ByteBuffer rgba, int width, int height, int stride, double pixelAspect) {
        if (closed) return;
        if (pixels == null) pixels = new NativeImage(width, height, false);
        int rowBytes = Math.multiplyExact(width, 4);
        if (width != pixels.getWidth() || height != pixels.getHeight()
                || stride < rowBytes || (long) (height - 1) * stride + rowBytes > rgba.remaining()) {
            throw new IllegalStateException("Unexpected introduction video dimensions");
        }
        long source = MemoryUtil.memAddress(rgba);
        long target = pixels.getPointer();
        if (stride == rowBytes) {
            MemoryUtil.memCopy(source, target, (long) height * rowBytes);
        } else {
            for (int row = 0; row < height; row++) {
                MemoryUtil.memCopy(source + (long) row * stride, target + (long) row * rowBytes, rowBytes);
            }
        }
        displayAspect = (double) width / height * (Double.isFinite(pixelAspect) && pixelAspect > 0 ? pixelAspect : 1);
        changed = true;
    }

    synchronized void draw(GuiGraphics graphics, int width, int height) {
        if (pixels == null || closed || width < 1 || height < 1) return;
        if (texture == null) {
            texture = new DynamicTexture(() -> "CosmicVideos introduction", pixels);
            texture.getTexture().setTextureFilter(FilterMode.LINEAR, false);
            Minecraft.getInstance().getTextureManager().register(ID, texture);
        } else if (changed) {
            texture.upload();
        }
        changed = false;
        var view = VideoViewport.fit(width, height, displayAspect);
        graphics.blit(ID, view.x(), view.y(), view.x() + view.width(), view.y() + view.height(), 0F, 1F, 0F, 1F);
    }

    @Override
    public synchronized void close() {
        closed = true;
        if (texture != null) Minecraft.getInstance().getTextureManager().release(ID);
        else if (pixels != null) pixels.close();
        texture = null;
        pixels = null;
    }
}
