// file: src/main/java/net/goui/cosmicdungeon/block/custom/CosmicMobSpawnerBlock.java
package net.goui.cosmicdungeon.block.custom;

import com.mojang.logging.LogUtils;
import net.goui.cosmicdungeon.block.entity.CosmicSpawnerBlockEntity;
import net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset;
import net.goui.cosmicdungeon.block.entity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.slf4j.Logger;

import javax.annotation.Nullable;

public class CosmicMobSpawnerBlock extends Block implements EntityBlock {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Toggle extra spawner debug logging with:
     * -Dcosmicdungeon.debugSpawner=true
     */
    private static final boolean DEBUG = Boolean.getBoolean("cosmicdungeon.debugSpawner");

    public CosmicMobSpawnerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            net.goui.cosmicdungeon.dungeon.metrics.DungeonMetricsService.spawner(serverPlayer);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (DEBUG) {
            LOGGER.debug("Creating CosmicSpawnerBlockEntity at {}", pos);
        }
        return new CosmicSpawnerBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type
    ) {
        // Only tick our own BE type
        if (type != ModBlockEntities.COSMIC_SPAWNER.get()) return null;

        if (level.isClientSide()) {
            return (lvl, pos, st, be) -> {
                if (be instanceof CosmicSpawnerBlockEntity cosmic) {
                    CosmicSpawnerBlockEntity.clientTick(lvl, pos, st, cosmic);
                }
            };
        }

        return (lvl, pos, st, be) -> {
            if (be instanceof CosmicSpawnerBlockEntity cosmic && lvl instanceof ServerLevel) {
                CosmicSpawnerBlockEntity.serverTick(lvl, pos, st, cosmic);
            }
        };
    }

    // Native nearby-block animation and ordinary dust depth testing: no outline, new render pass or packets.
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (random.nextInt(3) != 0 || !(level.getBlockEntity(pos) instanceof CosmicSpawnerBlockEntity cosmic)
                || !cosmic.isSpawnBlocked()) return;
        var face = net.minecraft.core.Direction.getRandom(random);
        if (level.getBlockState(pos.relative(face)).isSolidRender()) return;
        double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
        double y = pos.getY() + 0.2 + random.nextDouble() * 0.6;
        double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
        if (face.getStepX() != 0) x = pos.getX() + 0.5 + face.getStepX() * 0.52;
        if (face.getStepY() != 0) y = pos.getY() + 0.5 + face.getStepY() * 0.52;
        if (face.getStepZ() != 0) z = pos.getZ() + 0.5 + face.getStepZ() * 0.52;
        level.addParticle(new net.minecraft.core.particles.DustParticleOptions(0xB83A3A, 0.45F),
                x, y, z, 0, 0.005, 0);
    }

    @Override
    public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof CosmicSpawnerBlockEntity cosmic) {
            return cosmic.triggerEvent(id, param);
        }
        return super.triggerEvent(state, level, pos, id, param);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // Only projectile weapons gain pass-through; unrelated items retain the existing block interaction guard.
        if (stack.isEmpty()) return InteractionResult.PASS;
        boolean weapon = net.goui.cosmicdungeon.ammunition.AmmoChoices.weapon(stack);
        if (level.isClientSide()) return weapon ? InteractionResult.PASS : InteractionResult.SUCCESS;
        if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
                || !player.isShiftKeyDown()
                || !net.goui.cosmicdungeon.auth.AccessPolicy.isDeveloper(serverPlayer))
            return weapon ? InteractionResult.PASS : InteractionResult.FAIL;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CosmicSpawnerBlockEntity cosmic)) return InteractionResult.PASS;

        if (cosmic.isReadOnly()) {
            serverPlayer.displayClientMessage(net.minecraft.network.chat.Component.literal("Unsupported spawner data is read-only."), true);
            return InteractionResult.FAIL;
        }
        CosmicSpawnerPreset.Slot slot = toPresetSlot(player.getEquipmentSlotForItem(stack));
        if (slot == null) return InteractionResult.PASS;

        CosmicSpawnerPreset preset = cosmic.getSpawnerPreset();
        if (preset == null) {
            preset = CosmicSpawnerPreset.equipmentOverlay();
            ResourceLocation rl = ResourceLocation.tryParse(cosmic.getSpawnerEntityId());
            if (rl != null && BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
                preset.setEntityTypeId(rl);
            }
        }

        preset.setEquipment(slot, stack.copy());
        cosmic.setEquipmentOverride(preset);
        net.goui.cosmicdungeon.block.entity.CosmicSpawnerFeedback.copied(serverPlayer,hand,stack);
        return InteractionResult.CONSUME;
    }

    private static CosmicSpawnerPreset.Slot toPresetSlot(EquipmentSlot slot) {
        if (slot == null) return null;
        for (var presetSlot : CosmicSpawnerPreset.Slot.values()) {
            if (presetSlot.equipmentSlot == slot) {
                return presetSlot;
            }
        }
        return null;
    }
}
