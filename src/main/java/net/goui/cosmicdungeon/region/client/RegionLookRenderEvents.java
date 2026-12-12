// file: src/main/java/net/goui/cosmicdungeon/region/client/RegionLookRenderEvents.java
package net.goui.cosmicdungeon.region.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.OptionalDouble;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID, value = Dist.CLIENT)
public final class RegionLookRenderEvents {
    private RegionLookRenderEvents() {}

    /**
     * X-ray line pass for region outlines.
     *
     * NeoForge/Minecraft 1.21.10 moved shader/depth/blend/cull/write settings
     * out of RenderStateShard builder calls and into RenderPipeline.
     *
     * This clones the vanilla line pipeline's shader/uniform/sampler setup,
     * then changes only the behavior we need for the x-ray overlay:
     * - translucent blending
     * - no culling
     * - color write enabled
     * - depth write disabled
     * - depth test disabled
     */
    private static final RenderPipeline REGION_LOOK_LINES_XRAY_PIPELINE =
            overlayPipeline(RenderPipelines.LINES, "pipeline/region_look_lines_xray");

    private static final RenderType REGION_LOOK_LINES_XRAY = RenderType.create(
            "cosmicdungeon_region_look_lines_xray",
            1536,
            false,
            false,
            REGION_LOOK_LINES_XRAY_PIPELINE,
            RenderType.CompositeState.builder()
                    .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.empty()))
                    .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                    .setOutputState(RenderStateShard.ITEM_ENTITY_TARGET)
                    .createCompositeState(false)
    );

    private static final RenderType FACES = RenderType.create("cosmicdungeon_region_look_faces", 8192,
            false, true, overlayPipeline(RenderPipelines.DEBUG_QUADS, "pipeline/region_look_faces"),
            RenderType.CompositeState.builder().setOutputState(RenderStateShard.ITEM_ENTITY_TARGET).createCompositeState(false));

    private static RenderPipeline overlayPipeline(RenderPipeline base, String path) {

        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(ResourceLocation.fromNamespaceAndPath(
                        CosmicDungeonMod.MOD_ID, path
                ))
                .withVertexShader(base.getVertexShader())
                .withFragmentShader(base.getFragmentShader())
                .withVertexFormat(base.getVertexFormat(), base.getVertexFormatMode())
                .withPolygonMode(base.getPolygonMode())
                .withCull(false)
                .withBlend(BlendFunction.TRANSLUCENT)
                .withColorWrite(true, true)
                .withDepthWrite(false)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withColorLogic(base.getColorLogic())
                .withDepthBias(base.getDepthBiasScaleFactor(), base.getDepthBiasConstant());

        for (String sampler : base.getSamplers()) {
            builder.withSampler(sampler);
        }

        for (RenderPipeline.UniformDescription uniform : base.getUniforms()) {
            if (uniform.textureFormat() == null) {
                builder.withUniform(uniform.name(), uniform.type());
            } else {
                builder.withUniform(uniform.name(), uniform.type(), uniform.textureFormat());
            }
        }

        return builder.build();
    }

    private record Visible(AABB box, int rgb) {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        if (!RegionRecorder.authorized()) return;
        var preview = RegionRecorder.preview();
        boolean looking = RegionLookClient.isEnabled() && RegionLookClient.isInSameDimensionAsClient();
        if (!looking && preview == null) return;
        var mc = Minecraft.getInstance();
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        int radius = 16 * (mc.options.renderDistance().get() + 1);
        var regions = new ArrayList<Visible>();
        if (looking) for (var region : RegionLookClient.getRegionsToRender()) {
            project(regions, region, eye, radius);
        }
        if (preview != null) project(regions, preview, eye, radius);
        if (regions.isEmpty()) return;

        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        // End each pass before requesting the next shared buffer. Only faces use the slider.
        int alpha = RegionWalls.alpha(net.goui.cosmicdungeon.client.SpawnerHudClientConfig.REGION_WALL_OPACITY.get());
        if (alpha != 0) {
            var faces = buffers.getBuffer(FACES);
            for (var r : regions) drawFaces(pose, faces, r.box, (alpha << 24) | r.rgb);
            buffers.endBatch(FACES);
        }
        var lines = buffers.getBuffer(REGION_LOOK_LINES_XRAY);
        for (var r : regions) {
            int color = r.rgb;
            ShapeRenderer.renderLineBox(pose.last(), lines, r.box,
                    (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 0.90f);
        }
        buffers.endBatch(REGION_LOOK_LINES_XRAY);
    }

    private static void project(ArrayList<Visible> out, RegionLookClient.RenderRegion region, Vec3 eye, int radius) {
        var bounds = makeBox(region.min(), region.max());
        if (!RegionWalls.nearby(bounds, eye, radius)) return;
        // Subtract camera position in double precision before converting vertices to floats.
        out.add(new Visible(bounds.move(-eye.x, -eye.y, -eye.z), stableColorFromName(region.name()) & 0xFFFFFF));
    }

    private static void drawFaces(PoseStack pose, VertexConsumer consumer, AABB box, int argb) {
        for (int vertex = 0; vertex < 24; vertex++) {
            int index = RegionWalls.corner(vertex);
            consumer.addVertex(pose.last().pose(), (float)((index & 1) == 0 ? box.minX : box.maxX),
                    (float)((index & 2) == 0 ? box.minY : box.maxY),
                    (float)((index & 4) == 0 ? box.minZ : box.maxZ)).setColor(argb);
        }
    }

    private static AABB makeBox(net.minecraft.core.BlockPos min, net.minecraft.core.BlockPos max) {
        int minX = Math.min(min.getX(), max.getX());
        int minY = Math.min(min.getY(), max.getY());
        int minZ = Math.min(min.getZ(), max.getZ());
        int maxX = Math.max(min.getX(), max.getX());
        int maxY = Math.max(min.getY(), max.getY());
        int maxZ = Math.max(min.getZ(), max.getZ());
        return new AABB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
    }

    /**
     * Cheap stable color: hash -> HSV-ish spread -> RGB
     * (No allocations, deterministic across sessions)
     */
    private static int stableColorFromName(String name) {
        int h = (name == null ? 0 : name.hashCode());
        float hue = ((h & 0x7FFFFFFF) % 360) / 360.0F;
        float sat = 0.75F;
        float val = 0.95F;
        return hsvToRgb(hue, sat, val);
    }

    // Minimal HSV->RGB (0..1 floats), returns 0xRRGGBB
    private static int hsvToRgb(float h, float s, float v) {
        float hh = (h - Mth.floor(h)) * 6.0F;
        int i = (int) hh;
        float f = hh - i;
        float p = v * (1.0F - s);
        float q = v * (1.0F - f * s);
        float t = v * (1.0F - (1.0F - f) * s);

        float r;
        float g;
        float b;

        switch (i) {
            case 0 -> {
                r = v;
                g = t;
                b = p;
            }
            case 1 -> {
                r = q;
                g = v;
                b = p;
            }
            case 2 -> {
                r = p;
                g = v;
                b = t;
            }
            case 3 -> {
                r = p;
                g = q;
                b = v;
            }
            case 4 -> {
                r = t;
                g = p;
                b = v;
            }
            default -> {
                r = v;
                g = p;
                b = q;
            }
        }

        int ri = Mth.clamp((int) (r * 255.0F), 0, 255);
        int gi = Mth.clamp((int) (g * 255.0F), 0, 255);
        int bi = Mth.clamp((int) (b * 255.0F), 0, 255);

        return (ri << 16) | (gi << 8) | bi;
    }
}