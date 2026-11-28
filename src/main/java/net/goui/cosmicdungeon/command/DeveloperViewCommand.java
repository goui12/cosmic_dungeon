package net.goui.cosmicdungeon.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.auth.Authority;
import net.goui.cosmicdungeon.block.ModBlocks;
import net.goui.cosmicdungeon.dungeon.d1.WatsonMarkerData;
import net.goui.cosmicdungeon.network.DeveloperViewPayload;
import net.goui.cosmicdungeon.network.ModNetwork;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class DeveloperViewCommand {
    private static final Map<UUID, DeveloperViewPayload> ACTIVE = new HashMap<>();

    private DeveloperViewCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("xray")
                .requires(source -> AccessPolicy.isDeveloper(source.getPlayer()))
                .then(Commands.argument("radius", IntegerArgumentType.integer(0, DeveloperViewPayload.MAX_RADIUS))
                        .executes(context -> {
                            var source = context.getSource();
                            var player = source.getPlayer();
                            if (!AccessPolicy.isDeveloper(player)) return Authority.deny(source);
                            int radius = IntegerArgumentType.getInteger(context, "radius");
                            update(player, radius, true);
                            source.sendSuccess(() -> Component.literal(radius == 0
                                    ? "X-ray off." : "X-ray radius " + radius + " blocks. Use /xray 0 to turn it off."), false);
                            return 1;
                        })));
    }

    private static void update(ServerPlayer player, int radius, boolean resync) {
        var level = player.level();
        Optional<BlockPos> marker = Optional.empty();
        if (AccessPolicy.isDeveloper(player)) {
            if (WatsonMarkerData.isTemplateLevel(level)) {
                marker = WatsonMarkerData.get(level).position()
                        .filter(pos -> player.blockPosition().closerThan(pos, 72) && level.hasChunkAt(pos))
                        .filter(pos -> level.getBlockState(pos).is(ModBlocks.JOHN_WATSON.get()));
            }
        } else {
            radius = 0;
        }
        var old = ACTIVE.get(player.getUUID());
        if (radius == 0 && marker.isEmpty() && old == null) return;
        var next = new DeveloperViewPayload(level.dimension().location(), radius, marker);
        if (!resync && next.equals(old)) return;
        if (radius == 0 && marker.isEmpty()) ACTIVE.remove(player.getUUID());
        else ACTIVE.put(player.getUUID(), next);
        ModNetwork.sendTo(player, next);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var prior = ACTIVE.get(player.getUUID());
        if (prior != null && !AccessPolicy.isDeveloper(player)) {
            update(player, 0, false);
        } else if (player.tickCount % 10 == 0 && WatsonMarkerData.isTemplateLevel(player.level())) {
            update(player, prior == null ? 0 : prior.radius(), false);
        }
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) update(player, 0, true);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) update(player, 0, true);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        ACTIVE.clear();
    }
}
