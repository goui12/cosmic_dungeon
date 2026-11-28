package net.goui.cosmicdungeon.mixin;

import net.goui.cosmicdungeon.block.entity.CosmicSpawnerEntityIntrinsicDropData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla creates or plants its rose after the death-drop event has already finished. */
@Mixin(LivingEntity.class)
public abstract class CosmicSpawnerWitherRoseMixin {
    @Inject(method = "createWitherRose", at = @At("HEAD"), cancellable = true)
    private void cosmicdungeon$useSpawnerDropTable(LivingEntity killer, CallbackInfo callback) {
        if (killer instanceof WitherBoss && CosmicSpawnerEntityIntrinsicDropData.managed((LivingEntity)(Object)this))
            callback.cancel();
    }
}
