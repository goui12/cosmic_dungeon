package net.goui.cosmicdungeon.block.custom;

import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.dungeon.DungeonDefinitions;
import net.goui.cosmicdungeon.dungeon.d1.WatsonMarkerData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

@net.neoforged.fml.common.EventBusSubscriber(modid = net.goui.cosmicdungeon.CosmicDungeonMod.MOD_ID)
public final class JohnWatsonBlock extends Block {
    public JohnWatsonBlock(Properties properties) {
        super(properties);
    }

    public static Component duplicate(WatsonMarkerData.Site site) {
        return Component.literal("A John_Watson marker already exists in " + site.level().dimension().location()
                + " at " + site.pos().toShortString() + ". Break it to move Watson. ").withStyle(ChatFormatting.RED)
                .append(Component.literal("[Teleport to marker]").withStyle(style -> style.withColor(ChatFormatting.YELLOW)
                        .withUnderlined(true).withClickEvent(new ClickEvent.RunCommand("/d1 watson goto"))));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            if (!(context.getPlayer() instanceof ServerPlayer player) || !AccessPolicy.isDeveloper(player)) return null;
            if (!DungeonDefinitions.DUNGEON_1.containsDimension(level.dimension())) {
                player.sendSystemMessage(Component.literal("Place John_Watson in a Dungeon 1 template world."));
                return null;
            }
            var existing = WatsonMarkerData.templateSite(level.getServer());
            if (existing.isPresent()) {
                player.sendSystemMessage(duplicate(existing.get()));
                return null;
            }
            var blocked = net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads.blockedColumn(level, context.getClickedPos());
            if (blocked.isPresent()) {
                player.sendSystemMessage(Component.literal("Make room for a wool flag pad at " + blocked.get().toShortString() + "."));
                return null;
            }
        }
        return super.getStateForPlacement(context);
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void protectMarker(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getState().getBlock() instanceof JohnWatsonBlock && event.getPlayer() instanceof ServerPlayer player
                && !AccessPolicy.isDeveloper(player)) event.setCanceled(true);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (!(level instanceof ServerLevel serverLevel) || oldState.is(this)) return;
        var existing = WatsonMarkerData.templateSite(serverLevel.getServer());
        if (!DungeonDefinitions.DUNGEON_1.containsDimension(level.dimension())
                || existing.filter(site -> !site.matches(level, pos)).isPresent()) {
            serverLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return;
        }
        WatsonMarkerData.get(serverLevel).place(pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        if (DungeonDefinitions.DUNGEON_1.containsDimension(level.dimension()) && !level.getBlockState(pos).is(this)) {
            WatsonMarkerData.get(level).remove(pos);
        }
    }
}
