package net.goui.cosmicdungeon.client.video;

import net.minecraft.client.gui.GuiGraphics;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QuestIntroTest {
    private static class Session implements IntroPlayback {
        boolean end;
        int closed;
        public boolean finished() { return end; }
        public void render(GuiGraphics g, int w, int h) {}
        public void close() { closed++; }
    }

    @Test void missingAddonCanContinueAndDuplicateIsIgnored() {
        var intro = new QuestIntro();
        intro.accepted(false, () -> fail("Missing addon must never be loaded"));
        assertEquals(QuestIntro.State.MISSING, intro.state());
        intro.dismiss();
        intro.accepted(true, () -> fail("A duplicate cannot reopen playback"));
        assertFalse(intro.active());
    }

    @Test void independentViewersCanSkipAndFinishNaturally() {
        var first = new QuestIntro();
        var second = new QuestIntro();
        var one = new Session();
        var two = new Session();
        first.accepted(true, () -> one);
        second.accepted(true, () -> two);
        first.dismiss();
        first.dismiss();
        first.accepted(true, () -> fail("A duplicate cannot restart audio"));
        assertEquals(1, one.closed);
        assertTrue(second.active());
        two.end = true;
        second.render(null, 320, 240);
        assertFalse(second.active());
        assertEquals(1, two.closed);
    }

    @Test void startupAndDecodeFailuresOfferContinueAndReleaseResources() {
        var missingNative = new QuestIntro();
        missingNative.accepted(true, () -> { throw new UnsatisfiedLinkError("test"); });
        assertEquals(QuestIntro.State.FAILED, missingNative.state());
        missingNative.dismiss();
        assertFalse(missingNative.active());
        var intro = new QuestIntro();
        var failedSession = new Session() {
            @Override public void render(GuiGraphics g, int w, int h) { throw new IllegalStateException("test"); }
        };
        intro.accepted(true, () -> failedSession);
        intro.render(null, 10, 10);
        assertEquals(QuestIntro.State.FAILED, intro.state());
        assertEquals(1, failedSession.closed);
        intro.dismiss();
        assertFalse(intro.active());
    }
}
