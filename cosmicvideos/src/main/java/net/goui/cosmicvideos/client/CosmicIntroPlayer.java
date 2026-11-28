package net.goui.cosmicvideos.client;

import net.goui.cosmicdungeon.client.video.IntroPlayback;
import net.goui.cosmicdungeon.client.video.OpenIntroEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "cosmicvideos", dist = Dist.CLIENT)
public final class CosmicIntroPlayer {
    public CosmicIntroPlayer() {
        NeoForge.EVENT_BUS.addListener(CosmicIntroPlayer::offer);
    }

    private static void offer(OpenIntroEvent event) {
        event.player(CosmicIntroPlayer::open);
    }

    public static IntroPlayback open() {
        var path = ModList.get().getModFileById("cosmicvideos").getFile().getFilePath();
        var texture = new IntroTexture();
        float volume = Minecraft.getInstance().options.getSoundSourceVolume(SoundSource.MASTER);
        var playback = new MediaPlayback(() -> PackedIntro.input(path), texture::accept,
                MediaPlayback::openSpeakers, volume);
        return new IntroPlayback() {
            public void render(GuiGraphics graphics, int width, int height) {
                playback.check();
                try {
                    texture.draw(graphics, width, height);
                } catch (OutOfMemoryError error) {
                    throw new IllegalStateException("Insufficient memory for the intro texture", error);
                }
            }

            public boolean finished() {
                return playback.finished();
            }

            public void close() {
                try {
                    playback.close();
                } finally {
                    texture.close();
                }
            }
        };
    }
}
