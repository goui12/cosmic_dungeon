package net.goui.cosmicdungeon.achievement.plantflags;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.dungeon.DungeonLifecycleService;
import net.goui.cosmicdungeon.playerclass.api.ClassNbtUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class PlantFlagEvents {
    private PlantFlagEvents() {}

    private record Click(ServerLevel level, BlockPos target, net.minecraft.world.InteractionHand hand, Item item, PlantedBannerAttunement attunement) {}
    private record Pending(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state,
                           PlantedBannerAttunement attunement) {}
    private static final Map<UUID, Click> CLICKS = new HashMap<>();
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    /** A protected region grants one exception on top of the player's assigned objective wool. */
    public static boolean mayPlant(ServerPlayer player, ItemStack stack, BlockPos target) {
        return stack.getItem() instanceof BannerItem && mayPlant(player, PlantedBannerAttunement.from(stack), target);
    }

    private static boolean mayPlant(ServerPlayer player, PlantedBannerAttunement flag, BlockPos target) {
        return flag != null && flag.dungeon() == 1 && flag.classId().equals(ClassNbtUtil.getClassId(player))
                && WatsonFlagPads.forPlayer(player).filter(wool -> wool.above().equals(target)).isPresent();
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CLICKS.remove(player.getUUID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUse(net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)
                || event.getUsePhase() != net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK) return;
        CLICKS.remove(player.getUUID());
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof BannerItem)) return;
        var target = new BlockPlaceContext(event.getUseOnContext()).getClickedPos();
        var flag = PlantedBannerAttunement.from(stack);
        if (mayPlant(player, flag, target)) {
            CLICKS.put(player.getUUID(), new Click(player.level(), target.immutable(), event.getHand(), stack.getItem(), flag));
        }
    }

    public static boolean acceptedClick(ServerPlayer player, BlockPos target, BlockState placed) {
        var click = CLICKS.get(player.getUUID());
        return click != null && click.level() == player.level() && click.target().equals(target)
                && placed.getBlock() instanceof BannerBlock && placed.getBlock().asItem() == click.item()
                && player.getItemInHand(click.hand()).is(click.item())
                && click.attunement().equals(PlantedBannerAttunement.from(player.getItemInHand(click.hand())));
    }

    @SubscribeEvent
    public static void protectWool(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || AccessPolicy.isDeveloper(player)
                || !event.getState().is(net.minecraft.tags.BlockTags.WOOL)) return;
        var run = DungeonLifecycleService.findActiveRunForPlayer(player).orElse(null);
        if (run != null && WatsonFlagPads.isPad(player.level(), run, event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBannerPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || AccessPolicy.isDeveloper(player)) return;
        var run = DungeonLifecycleService.findActiveRunForPlayer(player).orElse(null);
        if (run == null || !run.dungeonId().equals("dungeon_1")
                || !WatsonFlagPads.isPad(player.level(), run, event.getPos().below())) return;
        if (!acceptedClick(player, event.getPos(), event.getPlacedBlock())) {
            event.setCanceled(true);
            player.sendSystemMessage(Component.literal("Use your class flag on your assigned wool pad."));
            return;
        }
        var click = CLICKS.remove(player.getUUID());
        // Another subscriber may still cancel; credit the committed server block at tick end.
        PENDING.put(player.getUUID(), new Pending(player, player.level(), event.getPos().immutable(),
                event.getPlacedBlock(), click.attunement()));
    }

    @SubscribeEvent
    public static void finishPlacement(ServerTickEvent.Post event) {
        CLICKS.clear();
        if (PENDING.isEmpty()) return;
        var placements = List.copyOf(PENDING.values());
        PENDING.clear();
        for (var p : placements) {
            if (p.level().getServer() == event.getServer() && p.player().level() == p.level()
                    && !p.player().isRemoved() && p.level().getBlockState(p.pos()).equals(p.state())) {
                PlantFlagService.recordFlagPlanted(p.player(), p.pos(), p.attunement());
            }
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        PENDING.clear();
        CLICKS.clear();
    }
}
