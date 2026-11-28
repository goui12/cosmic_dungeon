package net.goui.cosmicdungeon.client.developer;

import java.util.ArrayList;
import java.util.List;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads;
import net.goui.cosmicdungeon.block.ModBlocks;
import net.goui.cosmicdungeon.network.DeveloperViewPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID, value = Dist.CLIENT)
public final class DeveloperViewClient {
    private static DeveloperViewPayload grant;
    private static volatile ClientLevel activeLevel;
    private static volatile XraySphere sphere;
    private static List<WatsonFlagPads.PreviewFlag> sites = List.of();
    private static List<BannerBlockEntity> banners = List.of();
    private static long lastFlagCheck;

    private DeveloperViewClient() {}

    public static void accept(DeveloperViewPayload next) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().location().equals(next.dimension())) return;
        if (activeLevel != mc.level) clear();
        activeLevel = mc.level;
        grant = next;
        lastFlagCheck = Long.MIN_VALUE;
        refresh(mc);
    }

    /** A section worker must use the same mask for every block and its neighbors in this rebuild. */
    public static XraySphere forRegion(Level level) {
        return level == activeLevel ? sphere : null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (grant != null) refresh(Minecraft.getInstance());
    }

    private static void refresh(Minecraft mc) {
        if (mc.level != activeLevel || mc.player == null) {
            if (mc.level != null && mc.level == activeLevel) dirty(mc, sphere);
            clear();
            return;
        }
        BlockPos center = mc.player.blockPosition();
        XraySphere old = sphere;
        if (grant.radius() == 0 ? old != null
                : old == null || old.radius() != grant.radius() || !old.center().equals(center)) {
            sphere = grant.radius() == 0 ? null : new XraySphere(center.immutable(), grant.radius());
            // Moving by teleport must never invalidate every section between the two positions.
            dirty(mc, old);
            dirty(mc, sphere);
        }
        if (grant.marker().isEmpty()) {
            clearBanners();
            if (grant.radius() == 0) clear();
            return;
        }
        long now = mc.level.getGameTime();
        if (lastFlagCheck != Long.MIN_VALUE && now >= lastFlagCheck && now - lastFlagCheck < 10) return;
        lastFlagCheck = now;
        var marker = grant.marker().get();
        if (!mc.level.hasChunkAt(marker) || !mc.level.getBlockState(marker).is(ModBlocks.JOHN_WATSON.get())) {
            clearBanners();
            return;
        }
        var nextSites = WatsonFlagPads.previewFlags(mc.level, marker);
        if (sites.equals(nextSites)) return;
        sites = nextSites;
        List<BannerBlockEntity> visible = new ArrayList<>(sites.size());
        for (var flag : sites) {
            var banner = new BannerBlockEntity(flag.position(), flag.banner().defaultBlockState());
            // Only the render extractor receives this detached banner. No world/chunk has it installed.
            banner.setLevel(mc.level);
            visible.add(banner);
        }
        banners = visible;
    }

    private static void dirty(Minecraft mc, XraySphere mask) {
        if (mask == null) return;
        int r = mask.radius() + 1; // faces of the still-solid blocks just outside the sphere must be rebuilt too
        var p = mask.center();
        mc.levelRenderer.setSectionRangeDirty(
                SectionPos.blockToSectionCoord(p.getX() - r), SectionPos.blockToSectionCoord(p.getY() - r),
                SectionPos.blockToSectionCoord(p.getZ() - r), SectionPos.blockToSectionCoord(p.getX() + r),
                SectionPos.blockToSectionCoord(p.getY() + r), SectionPos.blockToSectionCoord(p.getZ() + r));
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        if (event.getLevel() != activeLevel || banners.isEmpty()) return;
        var dispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (var banner : banners) {
            var state = dispatcher.tryExtractRenderState(banner, partial, null);
            if (state != null) event.getRenderState().blockEntityRenderStates.add(state);
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() == activeLevel) clear();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        sphere = null;
        activeLevel = null;
        grant = null;
        clearBanners();
        lastFlagCheck = Long.MIN_VALUE;
    }

    private static void clearBanners() {
        sites = List.of();
        banners = List.of();
    }
}
