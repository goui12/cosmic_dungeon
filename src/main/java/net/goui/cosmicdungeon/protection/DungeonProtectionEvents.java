package net.goui.cosmicdungeon.protection;

import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.achievement.plantflags.PlantFlagEvents;
import net.goui.cosmicdungeon.region.RegionRegistryData;
import net.goui.cosmicdungeon.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.tags.BlockTags;
import net.goui.cosmicdungeon.block.ModBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

import java.util.Iterator;
import java.util.List;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class DungeonProtectionEvents {
    private DungeonProtectionEvents() {}

    private static final String EX_TORCH = "torch", EX_LADDER = "ladder", EX_WATER = "water";

    /**
     * Returns the effective region at a position,
     * resolving overlaps via RegionRegistryData rules.
     */
    private static RegionRegistryData.Region effectiveRegion(ServerLevel level, BlockPos pos) {
        RegionRegistryData data = RegionRegistryData.get(level);
        List<RegionRegistryData.Region> regions = data.regionsAt(level, pos);
        if (regions.isEmpty()) return null;
        return data.effectiveRegionFromList(regions);
    }

    private static boolean placement(ServerLevel level, RegionRegistryData.Region region, BlockState state) {
        String exception = isTorchLike(state) ? EX_TORCH : isLadderLike(state) ? EX_LADDER : isWaterLike(state) ? EX_WATER : null;
        return RegionRegistryData.get(level).blockRule(region, "place", exception, state.is(ModTags.Blocks.DUNGEONEER_PLACEABLE));
    }

    /** Both halves expose the same door or inventory. Check the linked cell without loading its chunk. */
    private static BlockPos linkedPosition(BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof DoorBlock)
            return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos.above();
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE)
            return pos.relative(ChestBlock.getConnectedDirection(state));
        return null;
    }

    private static String specificUse(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES)) return "doors";
        if (state.is(BlockTags.BUTTONS) || state.is(Blocks.LEVER)) return "redstone";
        if (state.is(Blocks.ENDER_CHEST) || state.hasBlockEntity()
                && level.getBlockEntity(pos) instanceof net.minecraft.world.Container) return "containers";
        return null;
    }

    /**
     * Identifies items that modify the world (placement / buckets / ignition).
     * These are handled by placement-specific events, not interact gating.
     */
    private static boolean isPlacementOrWorldModifyAttempt(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() instanceof BlockItem) return true;
        if (stack.getItem() instanceof BucketItem) return true;
        return stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE);
    }

    /* =====================================================================================
       BLOCK CLASSIFICATION HELPERS
       ===================================================================================== */

    /**
     * Determines whether a BlockState is considered torch-like.
     * Used in break/place backstop events.
     */
    private static boolean isTorchLike(BlockState state) {
        if (state == null) return false;

        // Preferred: tag-driven classification
        if (state.is(ModTags.Blocks.EX_PLACE_TORCH)
                || state.is(ModTags.Blocks.EX_BREAK_TORCH)
                || state.is(ModTags.Blocks.REGION_EX_TORCH_BLOCKS)) {
            return true;
        }

        // Hard fallback
        Block b = state.getBlock();
        return b == Blocks.TORCH
                || b == Blocks.WALL_TORCH
                || b == Blocks.SOUL_TORCH
                || b == Blocks.SOUL_WALL_TORCH
                || b == Blocks.REDSTONE_TORCH
                || b == Blocks.REDSTONE_WALL_TORCH;
    }

    /**
     * Determines whether a BlockState is considered ladder-like.
     */
    private static boolean isLadderLike(BlockState state) {
        if (state == null) return false;

        if (state.is(ModTags.Blocks.EX_PLACE_LADDER)
                || state.is(ModTags.Blocks.EX_BREAK_LADDER)
                || state.is(ModTags.Blocks.REGION_EX_LADDER_BLOCKS)) {
            return true;
        }

        Block b = state.getBlock();
        return b == Blocks.LADDER
                || b == Blocks.VINE
                || b == Blocks.WEEPING_VINES
                || b == Blocks.WEEPING_VINES_PLANT
                || b == Blocks.TWISTING_VINES
                || b == Blocks.TWISTING_VINES_PLANT
                || b == Blocks.SCAFFOLDING;
    }

    private static boolean isWaterLike(BlockState state) {
        if (state == null) return false;
        if (state.is(ModTags.Blocks.EX_PLACE_WATER)) return true;

        Block b = state.getBlock();
        return b == Blocks.WATER || b == Blocks.BUBBLE_COLUMN;
    }

    /* =====================================================================================
       ITEM CLASSIFICATION HELPERS
       ===================================================================================== */

    /**
     * Detects whether a held ItemStack will place a torch-like block.
     * Uses direct item checks first (most reliable),
     * then falls back to block/tag detection.
     */
    private static boolean isTorchItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;

        if (stack.is(Items.TORCH)
                || stack.is(Items.SOUL_TORCH)
                || stack.is(Items.REDSTONE_TORCH)) {
            return true;
        }

        Item item = stack.getItem();
        if (item instanceof BlockItem bi) {
            Block b = bi.getBlock();
            BlockState defaultState = b.defaultBlockState();
            if (isTorchLike(defaultState)) return true;

            return b == Blocks.TORCH
                    || b == Blocks.WALL_TORCH
                    || b == Blocks.SOUL_TORCH
                    || b == Blocks.SOUL_WALL_TORCH
                    || b == Blocks.REDSTONE_TORCH
                    || b == Blocks.REDSTONE_WALL_TORCH;
        }

        return false;
    }

    /**
     * Detects whether a held ItemStack will place a ladder-like block.
     */
    private static boolean isLadderItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();

        if (item instanceof BlockItem bi) {
            Block b = bi.getBlock();
            BlockState defaultState = b.defaultBlockState();
            if (isLadderLike(defaultState)) return true;

            return b == Blocks.LADDER
                    || b == Blocks.VINE
                    || b == Blocks.SCAFFOLDING;
        }
        return false;
    }

    /* =====================================================================================
       USE-ITEM-ON-BLOCK
       ===================================================================================== */

    /**
     * This is the EARLIEST safe interception point for block placement and bucket usage.
     *
     * NeoForge fires UseItemOnBlockEvent in three phases:
     * Buckets need an early guard. Ordinary BlockItem placement only runs after a block
     * declines to handle the click. Check just before Item.useOn, with EntityPlaceEvent as backstop.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseItemOnBlock(UseItemOnBlockEvent e) {
        if (e.getUsePhase() == UseItemOnBlockEvent.UsePhase.BLOCK) return;
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (!(e.getPlayer() instanceof ServerPlayer sp)) return;
        if (AccessPolicy.isDeveloper(sp)) return;

        ItemStack held = e.getItemStack();
        if (held == null || held.isEmpty()) return;

        // Placement occurs in the adjacent position (usually air),
        // not the clicked block itself.
        BlockPos clickedPos = e.getPos();
        BlockPos placePos = (e.getFace() != null)
                ? clickedPos.relative(e.getFace())
                : clickedPos;

        // --- Bucket handling ---
        if (held.getItem() instanceof BucketItem) {
            if (e.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK) return;
            RegionRegistryData.Region region = effectiveRegion(level, placePos);
            if (region == null) return;

            if (RegionRegistryData.get(level).blockRule(region, "place", held.is(Items.WATER_BUCKET) ? EX_WATER : null, false)) return;

            e.cancelWithResult(InteractionResult.FAIL);
            AccessPolicy.deny(sp, "You cannot use buckets here.");
            return;
        }

        // --- BlockItem handling ---
        if (held.getItem() instanceof BlockItem) {
            if (e.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK) return;
            placePos = new net.minecraft.world.item.context.BlockPlaceContext(e.getUseOnContext()).getClickedPos();
            RegionRegistryData.Region region = effectiveRegion(level, placePos);
            if (region == null) return;

            if (PlantFlagEvents.mayPlant(sp, held, placePos)) return;
            if (placement(level, region, ((BlockItem) held.getItem()).getBlock().defaultBlockState())) return;

            e.cancelWithResult(InteractionResult.FAIL);
            AccessPolicy.deny(sp, "You cannot place blocks here.");
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        if (AccessPolicy.isDeveloper(sp)) return;

        BlockPos pos = e.getPos();
        RegionRegistryData.Region region = effectiveRegion(level, pos);
        if (region == null) return;

        BlockState placed = e.getPlacedBlock();
        if (PlantFlagEvents.acceptedClick(sp, pos, placed) || placement(level, region, placed)) return;

        e.setCanceled(true);
        AccessPolicy.deny(sp, "You cannot place blocks here.");
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreakBlock(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (!(e.getPlayer() instanceof ServerPlayer sp)) return;
        if (AccessPolicy.isDeveloper(sp)) return;

        BlockPos pos = e.getPos();
        RegionRegistryData.Region region = effectiveRegion(level, pos);
        if (region == null) return;

        BlockState state = e.getState();
        Block block = state.getBlock();

        if (AccessPolicy.isBreakProtectedDevice(block) && !AccessPolicy.canBreakProtectedDevices(sp)) {
            e.setCanceled(true);
            AccessPolicy.deny(sp, "You cannot break that device.");
            return;
        }

        var data = RegionRegistryData.get(level);
        if (state.is(ModBlocks.COSMIC_MOB_SPAWNER.get())) {
            if (data.rule(region, "spawners").value()
                    && level.getBlockEntity(pos) instanceof net.goui.cosmicdungeon.block.entity.CosmicSpawnerBlockEntity spawner
                    && spawner.isOrdinaryDestructible()) return;
        } else {
            String exception = isTorchLike(state) ? EX_TORCH : isLadderLike(state) ? EX_LADDER : null;
            if (data.blockRule(region, "break", exception, state.is(ModTags.Blocks.DUNGEONEER_BREAKABLE))) return;
        }

        e.setCanceled(true);
        AccessPolicy.deny(sp, "You cannot break blocks here.");
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        if (AccessPolicy.isDeveloper(sp)) return;

        ItemStack held = e.getItemStack();
        boolean placementAttempt = isPlacementOrWorldModifyAttempt(held);

        BlockPos pos = e.getPos();
        RegionRegistryData.Region region = effectiveRegion(level, pos);
        BlockState state = level.getBlockState(pos);
        var linked = linkedPosition(pos, state);
        if (region == null && linked == null) return;
        Block block = state.getBlock();

        if (AccessPolicy.isUseProtectedDevice(block) && !AccessPolicy.canUseProtectedDevices(sp)) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
            AccessPolicy.deny(sp, "You cannot use that device.");
            return;
        }

        var data = RegionRegistryData.get(level);
        String specific = specificUse(level, pos, state);
        if (specific != null) {
            if ((region == null || data.rule(region, specific).value())
                    && (linked == null || data.allows(linked, level, specific))) return;
            if (placementAttempt) {
                // Allow a separately authorized placement without opening a denied container.
                e.setUseBlock(net.minecraft.util.TriState.FALSE);
                return;
            }
        } else if (region == null || placementAttempt || state.is(ModTags.Blocks.DUNGEONEER_INTERACTABLE)
                || data.rule(region, "interact").value()) return;

        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.FAIL);
        AccessPolicy.deny(sp, "You cannot interact here.");
    }
}
