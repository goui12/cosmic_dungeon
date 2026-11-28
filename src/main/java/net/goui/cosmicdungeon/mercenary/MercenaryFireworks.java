package net.goui.cosmicdungeon.mercenary;

import java.util.*;
import java.util.function.Predicate;
import net.goui.cosmicdungeon.item.ModItems;
import net.goui.cosmicdungeon.playerclass.d1.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.ItemStack;

/** Reuses the existing nearby snapshot; no material acquisition or additional world scan. */
public final class MercenaryFireworks {
    private MercenaryFireworks(){}
    public static boolean enabled(MercenaryEntity entity){
        return entity.contract()!=null&&"pyroclast".equals(entity.contract().classId());
    }
    /** Fill an empty hand after hiring, chest loadout or loading a legacy entity. */
    static void equipCrossbow(MercenaryEntity entity) {
        if (!enabled(entity) || entity.isHolding(stack -> stack.getItem() instanceof CrossbowItem)) return;
        for (var hand : InteractionHand.values()) {
            if (entity.getItemInHand(hand).isEmpty()) {
                entity.setItemInHand(hand, new ItemStack(Items.CROSSBOW));
                return;
            }
        }
    }

    static void tick(MercenaryEntity entity,int ticks){
        if(enabled(entity))entity.fireworks(entity.fireworks().advance(ticks,
                MercenarySkills.level(entity,MercenarySkill.FIREWORKS)));
    }
    // At most 48 existing candidates and eight possible aim points: <=384 distance comparisons.
    static LivingEntity choose(List<LivingEntity> candidates,Predicate<LivingEntity> eligible,double radius){
        var enemies=candidates.stream().limit(50).filter(eligible).limit(48).toList();
        LivingEntity best=null;int score=-1;
        for(int i=0;i<Math.min(8,enemies.size());i++){
            var center=enemies.get(i);int count=0;
            for(var target:enemies)if(center.distanceToSqr(target)<radius*radius)count++;
            if(count>score){score=count;best=center;}
        }
        return best;
    }
    static LivingEntity target(MercenaryEntity entity,List<LivingEntity> candidates){
        if(!enabled(entity)||entity.fireworks().count()==0)return null;
        var owner=MercenaryBrain.hirer(entity);if(owner==null)return null;
        return choose(candidates,t->MercenaryBrain.enemy(entity,t)&&owner.distanceToSqr(t)<=64&&entity.distanceToSqr(t)<=64
                &&entity.getSensing().hasLineOfSight(t),D1AbilityConfig.ROCKET_RADIUS.get());
    }
    static boolean launch(MercenaryEntity entity,LivingEntity target,ServerLevel level){
        if(!enabled(entity)||entity.fireworks().count()==0||!MercenaryBrain.enemy(entity,target)
                ||entity.distanceToSqr(target)>64||!entity.getSensing().hasLineOfSight(target))return false;
        equipCrossbow(entity);
        for (var hand : InteractionHand.values()) {
            var weapon = entity.getItemInHand(hand);
            if (weapon.getItem() instanceof CrossbowItem crossbow && !CrossbowItem.isCharged(weapon)) {
                return fire(entity, target, level, hand, weapon, crossbow);
            }
        }
        // Preserve full legacy loadouts and any crossbow already loaded with authored ammunition.
        var hand = InteractionHand.MAIN_HAND;
        var previous = entity.getItemInHand(hand);
        var issued = new ItemStack(Items.CROSSBOW);
        entity.setItemInHand(hand, issued);
        try {
            return fire(entity, target, level, hand, issued, (CrossbowItem) issued.getItem());
        } finally {
            entity.setItemInHand(hand, previous);
        }
    }

    private static boolean fire(MercenaryEntity entity, LivingEntity target, ServerLevel level, InteractionHand hand,
                                ItemStack weapon, CrossbowItem crossbow) {
        var charge = new ItemStack(ModItems.CINDERBITE.get());
        weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(charge));
        crossbow.performShooting(level, entity, hand, weapon, 1.6F, 0, target);
        if (CrossbowItem.isCharged(weapon)) {
            weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
            return false;
        }
        entity.fireworks(entity.fireworks().spend());
        entity.swing(hand);
        return true;
    }
}
