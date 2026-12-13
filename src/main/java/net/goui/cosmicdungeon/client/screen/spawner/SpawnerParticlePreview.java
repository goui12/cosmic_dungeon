package net.goui.cosmicdungeon.client.screen.spawner;

import com.google.gson.JsonParser;
import java.util.*;
import net.goui.cosmicdungeon.block.entity.EncounterSettings;
import net.goui.cosmicdungeon.console.client.ConsoleClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;

/** Animate the selected resource's sprite frames in the model panel. A world sample uses the actual provider. */
final class SpawnerParticlePreview {
    private final List<ResourceLocation> frames = new ArrayList<>();
    private String selection = "";
    private ParticleOptions sample;
    private long lastTick = -1;

    private void load(Minecraft mc, String value) {
        frames.clear(); selection = value; sample = null;
        try {
            sample = EncounterSettings.parse(value, mc.level.registryAccess());
            var id = ResourceLocation.parse(value.split("[{]", 2)[0]);
            var key = id.withPath("particles/" + id.getPath() + ".json");
            try (var reader = mc.getResourceManager().openAsReader(key)) {
                var textures = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("textures");
                if (textures != null) for (var t : textures) {
                    frames.add(ResourceLocation.parse(t.getAsString()));
                    if (frames.size() == 64) break;
                }
            }
        } catch (Exception noSprites) { frames.clear(); }
    }

    void draw(GuiGraphics g, String value, Font font, int x, int y, int w, int h) {
        if (value.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        boolean enabled = ConsoleClient.showMobParticles();
        g.drawCenteredString(font, font.plainSubstrByWidth(enabled ? value : "Auras disabled in Performance", w),
                x + w / 2, y + h - 10, 0xFF9ACBE4);
        if (!enabled) return;
        if (!value.equals(selection)) load(mc, value);
        long tick = mc.level.getGameTime();
        if (sample != null && lastTick != tick && tick % 5 == 0) {
            lastTick = tick;
            var p = mc.gameRenderer.getMainCamera();
            var pos = p.getPosition().add(mc.player.getLookAngle().scale(2));
            mc.level.addParticle(sample, pos.x, pos.y, pos.z, 0, 0.02, 0);
        }
        if (frames.isEmpty()) return;
        var atlas = mc.getAtlasManager().getAtlasOrThrow(TextureAtlas.LOCATION_PARTICLES);
        for (int i = 0; i < 6; i++) {
            double t = ((tick + 7 * i) % 40) / 40.0;
            var sprite = atlas.getSprite(frames.get((int)(t * frames.size())));
            g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite,
                    x + w / 2 + (int)(Math.sin(i * 2.4 + t * 2) * Math.min(w / 3, h / 3)) - 5,
                    y + h - 22 - (int)(t * (h - 40)), 10, 10, 0xEFFFFFFF);
        }
    }
}
