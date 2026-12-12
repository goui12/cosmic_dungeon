package net.goui.cosmicdungeon.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.goui.cosmicdungeon.protection.RegionEnvironment;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** NeoForge's general mob-grief check has no destination. Guard only the actual vanilla actions. */
// A protected candidate is ineligible before the AI takes an item, discards itself or makes drops.
@Mixin(targets = {"net.minecraft.world.entity.monster.EnderMan$EndermanTakeBlockGoal",
        "net.minecraft.world.entity.monster.Silverfish$SilverfishWakeUpFriendsGoal",
        "net.minecraft.world.entity.animal.Rabbit$RaidGardenGoal"})
abstract class RegionMobTargetsMixin {
    @WrapOperation(method="tick", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cosmicdungeon$eligible(Level level, BlockPos pos, Operation<BlockState> original) {
        var state = original.call(level, pos);
        if (state.isAir() || !(state.is(net.minecraft.tags.BlockTags.ENDERMAN_HOLDABLE)
                || state.getBlock() instanceof InfestedBlock || state.is(Blocks.CARROTS))) return state;
        return RegionEnvironment.denyMob(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }
}

@Mixin(targets = "net.minecraft.world.entity.monster.Silverfish$SilverfishMergeWithStoneGoal")
abstract class RegionInfestationMixin {
    @WrapOperation(method="start", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/LevelAccessor;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cosmicdungeon$host(LevelAccessor level, BlockPos pos, Operation<BlockState> original) {
        return RegionEnvironment.denyMob(level, pos) ? Blocks.AIR.defaultBlockState() : original.call(level, pos);
    }
}

@Mixin(targets = "net.minecraft.world.entity.monster.EnderMan$EndermanLeaveBlockGoal")
abstract class RegionEndermanPlaceMixin {
    @Inject(method="canPlaceBlock", at=@At("HEAD"), cancellable=true)
    private void cosmicdungeon$destination(Level level, BlockPos pos, BlockState carried, BlockState destination,
            BlockState below, BlockPos support, CallbackInfoReturnable<Boolean> cir) {
        if (RegionEnvironment.denyMob(level, pos)) cir.setReturnValue(false);
    }
}

@Mixin(EatBlockGoal.class)
abstract class RegionGrazeMixin {
    @WrapOperation(method="tick", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cosmicdungeon$grass(Level level, BlockPos pos, Operation<BlockState> original) {
        return RegionEnvironment.denyMob(level, pos) ? Blocks.AIR.defaultBlockState() : original.call(level, pos);
    }
}

@Mixin(targets = "net.minecraft.world.entity.animal.Fox$FoxEatBerriesGoal")
abstract class RegionBerriesMixin {
    @WrapOperation(method="onReachedTarget", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cosmicdungeon$berries(Level level, BlockPos pos, Operation<BlockState> original) {
        return RegionEnvironment.denyMob(level, pos) ? Blocks.AIR.defaultBlockState() : original.call(level, pos);
    }
}

@Mixin(RemoveBlockGoal.class)
abstract class RegionRemoveBlockMixin {
    @WrapOperation(method="tick", at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean cosmicdungeon$remove(Level level, BlockPos pos, boolean moving, Operation<Boolean> original) {
        return !RegionEnvironment.denyMob(level, pos) && original.call(level, pos, moving);
    }
}

@Mixin(HarvestFarmland.class)
abstract class RegionHarvestMixin {
    @Shadow private BlockPos aboveFarmlandPos;
    @Inject(method="tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/Villager;J)V", at=@At("HEAD"), cancellable=true)
    private void cosmicdungeon$harvest(ServerLevel level, Villager owner, long time, CallbackInfo ci) {
        if (aboveFarmlandPos != null && RegionEnvironment.denyMob(level, aboveFarmlandPos)) ci.cancel();
    }
}

@Mixin(Ravager.class)
abstract class RegionRavagerMixin {
    @WrapOperation(method="aiStep", at=@At(value="INVOKE", target="Lnet/minecraft/server/level/ServerLevel;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"))
    private boolean cosmicdungeon$ravage(ServerLevel level, BlockPos pos, boolean drops, Entity entity, Operation<Boolean> original) {
        return !RegionEnvironment.denyMob(level, pos) && original.call(level, pos, drops, entity);
    }
}

@Mixin(CropBlock.class)
abstract class RegionCropMixin {
    @WrapOperation(method="entityInside", at=@At(value="INVOKE", target="Lnet/minecraft/server/level/ServerLevel;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"))
    private boolean cosmicdungeon$crop(ServerLevel level, BlockPos pos, boolean drops, Entity entity, Operation<Boolean> original) {
        return !RegionEnvironment.denyMob(level, pos) && original.call(level, pos, drops, entity);
    }
}

@Mixin(TurtleEggBlock.class)
abstract class RegionEggMixin {
    @Inject(method="destroyEgg", at=@At("HEAD"), cancellable=true)
    private void cosmicdungeon$trample(Level level, BlockState state, BlockPos pos, Entity entity, int chance, CallbackInfo ci) {
        if (entity instanceof Mob && RegionEnvironment.denyMob(level, pos)) ci.cancel();
    }
}

@Mixin(SnowGolem.class)
abstract class RegionSnowMixin {
    @WrapOperation(method="aiStep", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean cosmicdungeon$snow(Level level, BlockPos pos, BlockState state, Operation<Boolean> original) {
        return !RegionEnvironment.denyMob(level, pos) && original.call(level, pos, state);
    }
}

@Mixin(SmallFireball.class)
abstract class RegionFireballMixin {
    @WrapOperation(method="onHitBlock", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean cosmicdungeon$fire(Level level, BlockPos pos, BlockState state, Operation<Boolean> original) {
        if (level instanceof ServerLevel server && (!RegionEnvironment.allows(server, pos, "spread")
                || ((SmallFireball)(Object)this).getOwner() instanceof Mob && RegionEnvironment.denyMob(level, pos))) return false;
        return original.call(level, pos, state);
    }
}
