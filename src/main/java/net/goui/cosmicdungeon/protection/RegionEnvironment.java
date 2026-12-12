package net.goui.cosmicdungeon.protection;

import net.goui.cosmicdungeon.block.ModBlocks;
import net.goui.cosmicdungeon.region.RegionRegistryData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.level.*;

/** Resolve the affected block, independent of actor location or the presence of players. */
@EventBusSubscriber(modid = "cosmicdungeon")
public final class RegionEnvironment {
    private RegionEnvironment() {}
    private static final ThreadLocal<ExplosionEvent.Detonate> SPECIAL = new ThreadLocal<>();

    public static boolean denyMob(net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
        return level instanceof ServerLevel server && !allows(server, pos, "mobgrief");
    }

    public static boolean allows(ServerLevel level, BlockPos pos, String key) {
        return RegionRegistryData.get(level).allows(pos, level, key);
    }

    /** The already authorized Pyroclast event has an allowlist of ordinary spawners only. */
    public static void postSpawnerDetonation(ExplosionEvent.Detonate event) {
        var previous = SPECIAL.get();
        SPECIAL.set(event);
        try { NeoForge.EVENT_BUS.post(event); }
        finally { if (previous == null) SPECIAL.remove(); else SPECIAL.set(previous); }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void explosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var data = RegionRegistryData.get(level);
        if (data.all().isEmpty()) return;
        boolean special = SPECIAL.get() == event;
        boolean mob = event.getExplosion().getIndirectSourceEntity() instanceof Mob;
        event.getAffectedBlocks().removeIf(pos -> {
            var matches = data.regionsAt(level, pos);
            if (matches.isEmpty()) return false;
            var r = data.effectiveRegionFromList(matches);
            if (!special && (!data.rule(r, "explode").value() || mob && !data.rule(r, "mobgrief").value())) return true;
            if (!special && (!level.hasChunkAt(pos) || !level.getBlockState(pos).is(ModBlocks.COSMIC_MOB_SPAWNER.get()))) return false;
            return !data.rule(r, "spawners").value() || !level.hasChunkAt(pos)
                    || !(level.getBlockEntity(pos) instanceof net.goui.cosmicdungeon.block.entity.CosmicSpawnerBlockEntity spawner)
                    || !spawner.isOrdinaryDestructible();
        });
    }

    @SubscribeEvent public static void destroy(LivingDestroyBlockEvent event) {
        if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level
                && !allows(level, event.getPos(), "mobgrief")) event.setCanceled(true);
    }

    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Mob && !(event.getEntity() instanceof net.minecraft.world.entity.monster.EnderMan) && event.getLevel() instanceof ServerLevel level
                && !allows(level, event.getPos(), "mobgrief")) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void lava(BlockEvent.FluidPlaceBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getNewState().is(net.minecraft.tags.BlockTags.FIRE)
                && !allows(level, event.getPos(), "spread")) event.setCanceled(true);
    }

    @SubscribeEvent public static void trample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getEntity() instanceof Mob && !(event.getEntity() instanceof net.minecraft.world.entity.monster.EnderMan) && event.getLevel() instanceof ServerLevel level
                && !allows(level, event.getPos(), "mobgrief")) event.setCanceled(true);
    }
}
