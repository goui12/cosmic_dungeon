package net.goui.cosmicdungeon.client.screen.spawner;

import java.util.*;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.block.entity.*;
import net.goui.cosmicdungeon.console.client.ConsoleClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID, value = Dist.CLIENT)
public final class SpawnerAura {
    private record Cached(String id, ParticleOptions options) {}
    private static final Map<LivingEntity,Cached> CACHE = new WeakHashMap<>();

    @SubscribeEvent public static void tick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof LivingEntity mob) || !(mob.level() instanceof ClientLevel world)
                || (mob.tickCount + mob.getId()) % 5 != 0 || !ConsoleClient.showMobParticles()
                || !mob.hasData(EncounterRuntime.PARTICLE.get())) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(mob) > 32 * 32) return;
        String id = mob.getData(EncounterRuntime.PARTICLE.get());
        var cached = CACHE.get(mob);
        if (cached == null || !id.equals(cached.id())) {
            ParticleOptions options = null;
            try { options = EncounterSettings.parse(id, world.registryAccess()); }
            catch (IllegalArgumentException unavailable) { /* Removed or changed particle. */ }
            cached = new Cached(id, options);
            CACHE.put(mob, cached);
        }
        if (cached.options() != null) world.addParticle(cached.options(), mob.getRandomX(0.9),
                mob.getRandomY(), mob.getRandomZ(0.9), 0, 0.02, 0);
    }
}
