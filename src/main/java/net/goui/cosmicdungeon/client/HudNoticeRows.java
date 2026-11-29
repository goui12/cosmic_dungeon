package net.goui.cosmicdungeon.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Reserves non-overlapping central notice rows for this rendered HUD frame. */
@EventBusSubscriber(modid = "cosmicdungeon", value = Dist.CLIENT)
public final class HudNoticeRows {
    private static int below;
    private static int above;

    private HudNoticeRows() {}

    @SubscribeEvent public static void begin(RenderGuiEvent.Pre event) {
        int center = event.getGuiGraphics().guiHeight() / 2;
        below = center + 16;
        above = center - 12;
    }

    public static int reserve(GuiGraphics graphics, int height) {
        var gui = Minecraft.getInstance().gui;
        int bottom = graphics.guiHeight() - Math.max(78, Math.max(gui.leftHeight, gui.rightHeight) + 16);
        if (below + height <= bottom) {
            int top = below;
            below += height + 2;
            return top;
        }
        int top = above - height;
        above = top - 2;
        return top;
    }
}
