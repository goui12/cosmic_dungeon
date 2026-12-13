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
import net.minecraft.world.item.Items;
import net.minecraft.tags.ItemTags;
import net.minecraft.network.chat.Component;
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
        if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
                || !net.goui.cosmicdungeon.auth.AccessPolicy.isDeveloper(serverPlayer)) return InteractionResult.FAIL;
        if (stack.isEmpty()) return InteractionResult.PASS;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CosmicSpawnerBlockEntity cosmic)) return InteractionResult.PASS;

        if (cosmic.isReadOnly()) {
            serverPlayer.displayClientMessage(net.minecraft.network.chat.Component.literal("Unsupported spawner data is read-only."), true);
            return InteractionResult.FAIL;
        }
        var slot = toPresetSlot(player.getEquipmentSlotForItem(stack));
        if (stack.is(Items.SHIELD)) slot=CosmicSpawnerPreset.Slot.OFFHAND;
        boolean equip=player.isShiftKeyDown() || (slot!=null && slot!=CosmicSpawnerPreset.Slot.MAINHAND)
                || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(Items.MACE)
                || stack.is(Items.TRIDENT) || net.goui.cosmicdungeon.ammunition.AmmoChoices.weapon(stack);
        if (equip && slot==null) slot=CosmicSpawnerPreset.Slot.MAINHAND;

        CosmicSpawnerPreset preset = cosmic.getSpawnerPreset();
        if (preset == null) {
            preset = CosmicSpawnerPreset.equipmentOverlay();
            ResourceLocation rl = ResourceLocation.tryParse(cosmic.getSpawnerEntityId());
            if (rl != null && BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
                preset.setEntityTypeId(rl);
            }
        }

        var type=ResourceLocation.tryParse(cosmic.getSpawnerEntityId());
        var mob=type==null?Component.literal("mob"):BuiltInRegistries.ENTITY_TYPE.getOptional(type)
                .map(net.minecraft.world.entity.EntityType::getDescription).orElse(Component.literal("mob"));
        Component feedback;
        if (equip) {
            preset.setEquipment(slot,stack.copyWithCount(1));
            feedback=Component.literal("Equipped ").append(stack.getHoverName()).append(" on ").append(mob).append(" spawner.");
        } else {
            try {
                var previous=preset.addHeldDrop(stack,serverPlayer.registryAccess());
                if (previous.isPresent()) {
                    serverPlayer.displayClientMessage(Component.empty().append(stack.getHoverName())
                            .append(" already drops from ").append(mob).append(" at "+previous.get()*100+"%."),true);
                    return InteractionResult.CONSUME;
                }
            } catch (IllegalArgumentException invalid) {
                serverPlayer.displayClientMessage(Component.literal(invalid.getMessage()),true);
                return InteractionResult.FAIL;
            }
            feedback=Component.literal("Added ").append(stack.getHoverName()).append(" to ").append(mob).append(" spawner drops at 0%.");
        }
        cosmic.setEquipmentOverride(preset);
        serverPlayer.displayClientMessage(feedback,true);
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
