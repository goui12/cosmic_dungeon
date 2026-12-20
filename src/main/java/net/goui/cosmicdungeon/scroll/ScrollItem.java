package net.goui.cosmicdungeon.scroll;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.block.entity.SpawnerBossGroups;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData;
import net.goui.cosmicdungeon.network.ModNetwork;
import net.goui.cosmicdungeon.transaction.InventoryTransactionGuard;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class ScrollItem extends Item {
    private static final Map<ServerPlayer, ScrollSession> SESSIONS = new WeakHashMap<>();

    public ScrollItem(Properties properties) { super(properties.stacksTo(1)); }

    private static long activeRun(ServerLevel level) {
        if (!SpawnerBossGroups.activeRun(level)) return 0;
        return DungeonRunRegistryData.get(level.getServer()).findRunForInstanceDimension(level.dimension())
                .map(DungeonRunRegistryData.RunRecord::runId).orElse(0L);
    }

    private static boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasDisconnected()
                && InventoryTransactionGuard.beforeCurrentInventoryAction(player);
    }

    private static int slot(ServerPlayer player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : -1;
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer server)) return InteractionResult.SUCCESS;
        var stack = server.getItemInHand(hand);
        if (!eligible(server) || !stack.is(this) || stack.getCount() != 1) return InteractionResult.FAIL;
        ScrollContent page;
        try {
            page = ScrollContent.read(stack);
        } catch (IllegalArgumentException invalid) {
            AccessPolicy.deny(server, "This Scroll could not be opened. The item was kept.");
            return InteractionResult.FAIL;
        }
        var session = new ScrollSession(UUID.randomUUID(), hand, slot(server, hand), stack, stack.copy(),
                server.level().dimension(), activeRun(server.level()), AccessPolicy.isDeveloper(server));
        SESSIONS.put(server, session);
        ModNetwork.sendTo(server, new ScrollPayloads.Open(session.token(), session.developer(), session.disposable(),
                page.title(), page.text()));
        return InteractionResult.CONSUME;
    }

    static void finish(ServerPlayer player, ScrollPayloads.Finish request) {
        var session = SESSIONS.get(player);
        if (session == null || !session.token().equals(request.token())) return;
        SESSIONS.remove(player); // consume the nonce before any mutation, even on rejection
        if (!eligible(player)) {
            AccessPolicy.deny(player, "Scroll unavailable. No changes were made.");
            return;
        }
        var stack = player.getItemInHand(session.hand());
        var decision = session.resolve(request, stack, slot(player, session.hand()), player.level().dimension(),
                activeRun(player.level()), AccessPolicy.isDeveloper(player));
        switch (decision) {
            case REJECT -> {
                AccessPolicy.deny(player, "Scroll or access changed. Reopen the Scroll.");
                return;
            }
            case KEEP -> { return; }
            case SAVE -> {
                ScrollContent content;
                try {
                    content = new ScrollContent(request.title(), request.text());
                } catch (IllegalArgumentException invalid) {
                    AccessPolicy.deny(player, "The Scroll text was invalid. The original was kept.");
                    return;
                }
                content.write(stack);
                player.displayClientMessage(Component.literal("Scroll saved."), true);
            }
            case CONSUME -> player.setItemInHand(session.hand(), ItemStack.EMPTY);
        }
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
    }

    @SubscribeEvent public static void rename(AnvilUpdateEvent event) {
        if (event.getLeft().getItem() instanceof ScrollItem && event.getPlayer() instanceof ServerPlayer player
                && !AccessPolicy.isDeveloper(player)) event.setCanceled(true);
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SESSIONS.remove(player);
    }

    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SESSIONS.remove(player);
    }

    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { SESSIONS.clear(); }
}
