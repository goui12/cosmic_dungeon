package net.goui.cosmicdungeon.client.tutorial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.block.custom.SpectralBloomBlock;
import net.goui.cosmicdungeon.client.SpawnerHudClientConfig;
import net.goui.cosmicdungeon.network.TutorialHintsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID, value = Dist.CLIENT)
public final class TutorialHintsClient {
    private static final int SEARCH_RADIUS = 6;
    private static final int RANGE_SQUARED = 25;
    private static final int BLOOM_COLOR = 0xFF6FFFF6;
    private static final int FLAG_COLOR = 0xFFFFDD38;
    private static TutorialHintsPayload state = TutorialHintsPayload.EMPTY;
    private static final List<BlockPos> plants = new ArrayList<>();
    private static List<ItemEntity> drops = List.of();
    private static final List<Vec3> visibleBlooms = new ArrayList<>();
    private static Vec3 visiblePad;
    private static BlockPos searchOrigin;
    private static ClientLevel searchedLevel;

    private TutorialHintsClient() {}

    public static void accept(TutorialHintsPayload update) {
        if (state.run() != update.run() || !state.dimension().equals(update.dimension())
                || state.blooms() >= 0 && update.blooms() < 0) {
            clearTargets();
        }
        if (!state.pad().equals(update.pad())) visiblePad = null;
        state = update;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        state = TutorialHintsPayload.EMPTY;
        clearTargets();
    }

    private static void clearTargets() {
        searchOrigin = null;
        searchedLevel = null;
        plants.clear();
        drops = List.of();
        visibleBlooms.clear();
        visiblePad = null;
    }

    private static boolean enabled(Minecraft mc) {
        return state.run() != 0 && mc.player != null && mc.level != null
                && mc.level.dimension().location().equals(state.dimension())
                && mc.player.isAlive() && !mc.player.isSpectator() && SpawnerHudClientConfig.TUTORIALS_ENABLED.get()
                && !mc.options.hideGui && mc.screen == null && mc.getCameraEntity() == mc.player;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (!enabled(mc)) {
            if (searchedLevel != null) clearTargets();
            return;
        }
        if (mc.level != searchedLevel) {
            clearTargets();
            searchedLevel = mc.level;
        }
        var player = mc.player;
        Vec3 feet = player.position();
        visiblePad = null;
        if (state.pad().isPresent()) {
            Vec3 padTop = Vec3.atBottomCenterOf(state.pad().get().above());
            if (inRange(feet, padTop)) visiblePad = padTop;
        }

        visibleBlooms.clear();
        if (state.blooms() < 0) return;
        var center = player.blockPosition();
        if (searchOrigin == null || !searchOrigin.closerThan(center, 2) || player.tickCount % 10 == 0) {
            refreshNearby(mc.level, center);
        }
        for (var pos : plants) {
            var point = Vec3.atBottomCenterOf(pos);
            if (inRange(feet, point) && mc.level.getBlockState(pos).getBlock() instanceof SpectralBloomBlock) {
                visibleBlooms.add(point.add(0, 0.85, 0));
            }
        }
        for (var drop : drops) {
            if (drop.isAlive() && isDroppedBloom(drop) && inRange(feet, drop.position())) {
                visibleBlooms.add(drop.position().add(0, 0.48, 0));
            }
        }
    }

    static boolean inRange(Vec3 feet, Vec3 target) {
        return feet.distanceToSqr(target) <= RANGE_SQUARED;
    }

    private static boolean isDroppedBloom(ItemEntity drop) {
        return drop.getItem().getItem() instanceof BlockItem item && item.getBlock() instanceof SpectralBloomBlock;
    }

    /** Restrict scans to local loaded chunk sections whose palette actually contains a spectral Bloom. */
    private static void refreshNearby(ClientLevel level, BlockPos center) {
        searchOrigin = center;
        plants.clear();
        var min = center.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS);
        var max = center.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS);
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++) {
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++) {
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                int lowerY = Math.max(min.getY(), level.getMinY());
                int upperY = Math.min(max.getY(), level.getMaxY());
                for (int sy = lowerY >> 4; sy <= upperY >> 4; sy++) {
                    var section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                    if (!section.maybeHas(state -> state.getBlock() instanceof SpectralBloomBlock)) continue;
                    for (var cursor : BlockPos.betweenClosed(
                            Math.max(min.getX(), cx << 4), Math.max(lowerY, sy << 4), Math.max(min.getZ(), cz << 4),
                            Math.min(max.getX(), (cx << 4) + 15), Math.min(upperY, (sy << 4) + 15),
                            Math.min(max.getZ(), (cz << 4) + 15))) {
                        if (chunk.getBlockState(cursor).getBlock() instanceof SpectralBloomBlock) plants.add(cursor.immutable());
                    }
                }
            }
        }
        drops = level.getEntitiesOfClass(ItemEntity.class, AABB.encapsulatingFullBlocks(min, max),
                TutorialHintsClient::isDroppedBloom);
    }

    @SubscribeEvent
    public static void arrows(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        var mc = Minecraft.getInstance();
        if (!enabled(mc) || visibleBlooms.isEmpty() && visiblePad == null) return;
        var pose = event.getPoseStack();
        var camera = mc.gameRenderer.getMainCamera();
        var eye = camera.getPosition();
        var buffer = mc.renderBuffers().bufferSource();
        var type = RenderType.lines();
        var vertices = buffer.getBuffer(type);
        pose.pushPose();
        try {
            pose.translate(-eye.x, -eye.y, -eye.z);
            // The label remains legible throughout the slow flash.
            if (mc.player.tickCount % 20 < 14) {
                for (var bloom : visibleBlooms) drawArrow(pose, vertices, bloom, BLOOM_COLOR);
            }
            if (visiblePad != null) drawArrow(pose, vertices, visiblePad.add(0, 0.12, 0), FLAG_COLOR);
        } finally {
            pose.popPose();
            buffer.endBatch(type);
        }
    }

    /** A short stem and four arrowhead edges stay recognizable from every side. */
    private static void drawArrow(PoseStack pose, VertexConsumer vertices, Vec3 tip, int color) {
        pose.pushPose();
        try {
            pose.translate(tip.x, tip.y, tip.z);
            var matrix = pose.last();
            line(matrix, vertices, 0, 0.55f, 0, color);
            line(matrix, vertices, 0.15f, 0.18f, 0, color);
            line(matrix, vertices, -0.15f, 0.18f, 0, color);
            line(matrix, vertices, 0, 0.18f, 0.15f, color);
            line(matrix, vertices, 0, 0.18f, -0.15f, color);
        } finally {
            pose.popPose();
        }
    }

    private static void line(PoseStack.Pose pose, VertexConsumer vertices, float x, float y, float z, int color) {
        float scale = 1.0f / (float) Math.sqrt(x * x + y * y + z * z);
        float nx = x * scale, ny = y * scale, nz = z * scale;
        vertices.addVertex(pose, 0, 0, 0).setColor(color).setNormal(pose, nx, ny, nz);
        vertices.addVertex(pose, x, y, z).setColor(color).setNormal(pose, nx, ny, nz);
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (!enabled(mc) || visibleBlooms.isEmpty() && visiblePad == null) return;
        var graphics = event.getGuiGraphics();
        int rows = (visibleBlooms.isEmpty() ? 0 : 1) + (visiblePad == null ? 0 : 1);
        int y = net.goui.cosmicdungeon.client.HudNoticeRows.reserve(graphics, rows * (mc.font.lineHeight + 2));
        if (!visibleBlooms.isEmpty()) {
            graphics.drawCenteredString(mc.font, Component.translatable("hud.cosmicdungeon.tutorials.blooms", state.blooms()),
                    graphics.guiWidth() / 2, y, BLOOM_COLOR);
            y += mc.font.lineHeight + 2;
        }
        if (visiblePad != null) {
            graphics.drawCenteredString(mc.font, Component.translatable("hud.cosmicdungeon.tutorials.flag"),
                    graphics.guiWidth() / 2, y, FLAG_COLOR);
        }
    }
}
