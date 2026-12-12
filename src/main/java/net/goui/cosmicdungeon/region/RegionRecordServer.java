package net.goui.cosmicdungeon.region;

import java.util.*;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.network.ModNetwork;
import net.goui.cosmicdungeon.network.RegionRecordingPayloads.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** No movement stream. Rotate a per-connection grant on real teleports to reject stale Stop packets. */
@EventBusSubscriber(modid="cosmicdungeon")
public final class RegionRecordServer {
    private static final Map<ServerPlayer, Access> GRANTS = new WeakHashMap<>();
    private RegionRecordServer() {}

    public static void refresh(ServerPlayer p) {
        if (p.connection == null || !p.connection.hasChannel(Access.TYPE)) return;
        var dimension = p.level().dimension().location();
        if (p.isAlive() && AccessPolicy.isDeveloper(p)) {
            var grant = new Access(UUID.randomUUID(), dimension);
            GRANTS.put(p, grant);
            ModNetwork.sendTo(p, grant);
        } else if (GRANTS.remove(p) != null) {
            ModNetwork.sendTo(p, new Access(Access.DISABLED, dimension));
        }
    }

    @SubscribeEvent public static void tick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 10 == 0) syncRank(p);
    }
    public static void syncRank(ServerPlayer p) {
        var old = GRANTS.get(p);
        if ((old != null) != (p.isAlive() && AccessPolicy.isDeveloper(p))
                || old != null && !p.level().dimension().location().equals(old.dimension())) refresh(p);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) GRANTS.remove(p);
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) refresh(p);
    }
    @SubscribeEvent public static void died(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) GRANTS.remove(p);
    }

    static boolean accepts(Access grant, Submit request, boolean developer, boolean alive,
            net.minecraft.resources.ResourceLocation dimension) {
        return developer && alive && grant != null && !Access.DISABLED.equals(grant.session())
                && grant.session().equals(request.session()) && grant.dimension().equals(request.dimension())
                && request.dimension().equals(dimension);
    }

    public static void submit(ServerPlayer p, Submit request) {
        var level = p.level();
        var grant = GRANTS.get(p);
        var bounds = request.box();
        if (!accepts(grant, request, AccessPolicy.isDeveloper(p), p.isAlive(), level.dimension().location())) {
            p.sendSystemMessage(Component.literal("Region recording expired. Start again in this world."));
            return;
        }
        if (RegionAuthoring.temporary(level.dimension())) {
            p.sendSystemMessage(Component.literal(RegionAuthoring.HINT));
            return;
        }
        if (!RegionBounds.validName(request.name()) || !bounds.valid()
                || !level.isInWorldBounds(bounds.min()) || !level.isInWorldBounds(bounds.max())
                || !level.getWorldBorder().isWithinBounds(bounds.min()) || !level.getWorldBorder().isWithinBounds(bounds.max())) {
            p.sendSystemMessage(Component.literal("Invalid region name or bounds. Nothing saved."));
            return;
        }
        var data = RegionRegistryData.get(level);
        if (!data.create(request.name(), request.dimension().toString(), bounds.min(), bounds.max())) {
            p.sendSystemMessage(Component.literal("Region already exists. Choose a different name."));
            return;
        }
        p.sendSystemMessage(Component.literal("Created " + request.name() + " • " + bounds.dimensions()));
    }
}
