package net.goui.cosmicdungeon.playerclass.skill;

import net.goui.cosmicdungeon.mercenary.MercenaryEntity;
import net.goui.cosmicdungeon.mercenary.MercenaryPotions;
import net.goui.cosmicdungeon.mercenary.MercenarySkillEffects;
import net.goui.cosmicdungeon.playerclass.theurgist.TheurgistPotionProtection;
import net.goui.cosmicdungeon.potion.ModPotions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** Separate targeting for direct Harm and party-thrown splash Poison. */
public final class CombatPotions {
    private CombatPotions() {}
    private static final double RANGE = 8;

    public static boolean handle(ThrownSplashPotion shot, ServerLevel level, ItemStack stack, HitResult hit) {
        var contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        var base = contents.potion().orElse(null);
        if (base == null) return false;
        boolean direct = base.is(ModPotions.THROWABLE_HARM);
        if (!direct && !base.is(Potions.POISON) && !base.is(Potions.LONG_POISON) && !base.is(Potions.STRONG_POISON))
            return false;
        var owner = shot.getOwner();
        // Witches keep their native attacks. Unattributed direct harm must never become a splash.
        if (!(owner instanceof ServerPlayer || owner instanceof MercenaryEntity))
            return direct || shot.getPersistentData().contains(TheurgistPotionProtection.SOURCE);
        var caster = (LivingEntity)owner;
        if (direct) {
            if (hit instanceof EntityHitResult impact && impact.getEntity() instanceof LivingEntity target
                    && eligible(caster,target)) apply(shot,level,stack,contents.getAllEffects(),target,1.0);
            return true;
        }
        var origin = hit.getLocation();
        var start = hit instanceof BlockHitResult block
                ? origin.add(Vec3.atLowerCornerOf(block.getDirection().getUnitVec3i()).scale(0.001)) : origin;
        for (var target : level.getEntitiesOfClass(LivingEntity.class, new AABB(origin,origin).inflate(RANGE + 0.001))) {
            if (origin.distanceToSqr(target.position()) > RANGE*RANGE || !eligible(caster,target)) continue;
            if (level.clip(new ClipContext(start,target.getEyePosition(),ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,shot)).getType()!=HitResult.Type.MISS) continue;
            apply(shot, level, stack, base.value().getEffects(), target, 1.0, true);
            // Extra effects still use the native splash bounds and falloff, behind the same safety checks.
            if (!contents.customEffects().isEmpty()) {
                var box = shot.getBoundingBox().move(origin.subtract(shot.position()));
                if (!box.inflate(4, 2, 4).intersects(target.getBoundingBox())) continue;
                float margin = net.minecraft.world.entity.projectile.ProjectileUtil.computeMargin(shot);
                double distance = box.distanceToSqr(target.getBoundingBox().inflate(margin));
                if (distance < 16)
                    apply(shot,level,stack,contents.customEffects(),target,1.0 - Math.sqrt(distance) / 4.0);
            }
        }
        return true;
    }

    private static boolean eligible(LivingEntity caster, LivingEntity target) {
        return target.isAlive() && target.isAffectedByPotions() && ChargedClassSkills.enemy(caster,target);
    }

    private static void apply(ThrownSplashPotion shot, ServerLevel level, ItemStack stack,
                              Iterable<MobEffectInstance> effects, LivingEntity target, double power) {
        apply(shot,level,stack,effects,target,power,false);
    }

    private static void apply(ThrownSplashPotion shot, ServerLevel level, ItemStack stack,
                              Iterable<MobEffectInstance> effects, LivingEntity target, double power, boolean basePoison) {
        var attack = ClassSkills.projectile(shot);
        float scale = stack.getOrDefault(DataComponents.POTION_DURATION_SCALE,1.0f);
        for (var template : effects) {
            var effect = template.getEffect().value();
            if (!TheurgistPotionProtection.allows(shot,target,effect) || !MercenaryPotions.allows(shot,target,effect)) continue;
            if (effect.isInstantenous()) {
                MercenarySkillEffects.instant(shot,target,effect,() -> SkillPotions.instant(
                        attack,effect,level,shot,shot.getOwner(),target,template.getAmplifier(),power));
            } else {
                var dose = new MobEffectInstance(template.getEffect(),template.mapDuration(t -> (int)(t * scale * power + 0.5)),
                        template.getAmplifier() + (basePoison && template.getEffect().equals(net.minecraft.world.effect.MobEffects.POISON) ? 1 : 0),template.isAmbient(),template.isVisible(),template.showIcon());
                if (dose.endsWithin(20)) continue;
                MercenarySkillEffects.timed(shot,target,dose,
                        () -> SkillPotions.timed(attack,target,dose,shot.getEffectSource(),shot));
            }
        }
    }
}
