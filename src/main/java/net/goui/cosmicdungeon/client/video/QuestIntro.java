package net.goui.cosmicdungeon.client.video;

import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import java.util.function.Supplier;

/** One presentation per selector instance. The server independently deduplicates across sessions. */
public final class QuestIntro {
    public enum State { CLOSED, PLAYING, MISSING, FAILED }
    private State state = State.CLOSED;
    private boolean received;
    private IntroPlayback playback;

    public State state() { return state; }
    public boolean active() { return state != State.CLOSED; }

    public void accepted() {
        accepted(ModList.get().isLoaded("cosmicvideos"), () -> NeoForge.EVENT_BUS.post(new OpenIntroEvent()).open());
    }

    void accepted(boolean installed, Supplier<IntroPlayback> factory) {
        if (received) return;
        received = true;
        if (!installed) {
            state = State.MISSING;
            return;
        }
        try {
            playback = java.util.Objects.requireNonNull(factory.get());
            state = State.PLAYING;
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
        }
    }

    public void render(GuiGraphics graphics, int width, int height) {
        if (state != State.PLAYING) return;
        try {
            // GuiGraphics submits later in the frame. End playback before enqueueing a texture draw.
            if (playback.finished()) dismiss();
            else playback.render(graphics, width, height);
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
        }
    }

    private void failed(Throwable failure) {
        LogUtils.getLogger().warn("Failed to play the CosmicVideos introduction", failure);
        dismiss();
        state = State.FAILED;
    }

    public void dismiss() {
        state = State.CLOSED;
        var session = playback;
        playback = null;
        if (session != null) {
            try {
                session.close();
            } catch (RuntimeException | LinkageError failure) {
                LogUtils.getLogger().warn("Failed to release the CosmicVideos player", failure);
            }
        }
    }
}
