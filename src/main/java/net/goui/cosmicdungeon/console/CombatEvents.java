package net.goui.cosmicdungeon.console;

import java.util.*;
import net.goui.cosmicdungeon.mercenary.MercenaryEntity;
import net.goui.cosmicdungeon.mercenary.MercenaryPotions;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.goui.cosmicdungeon.playerclass.skill.*;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import static net.goui.cosmicdungeon.console.Feed.*;
import static net.goui.cosmicdungeon.console.ConsoleEvents.*;

/** Capture final server resolutions. Do not infer damage from health polling or client attack animation. */
@EventBusSubscriber(modid="cosmicdungeon")
public final class CombatEvents {
    private CombatEvents(){}
    private static final Map<Entity,Float> health=new IdentityHashMap<>();
    private static final Map<Entity,Entity> critical=new IdentityHashMap<>();
    private static final Map<LivingEntity,Map<UUID,Integer>> contributors=new WeakHashMap<>();
    static void endTick(){
        health.clear();critical.clear();
        if(!enabled())contributors.clear();
    }
    static void forget(UUID id){
        contributors.values().forEach(set->set.remove(id));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void missed(ProjectileImpactEvent e){
        if(e.getProjectile() instanceof AbstractArrow arrow&&arrow.level() instanceof ServerLevel&&enabled()
                &&e.getRayTraceResult() instanceof net.minecraft.world.phys.BlockHitResult
                &&arrow.getPierceLevel()==0&&arrow.getOwner() instanceof ServerPlayer p)
            emit(p,"Your arrow struck a block.",MISS);
    }
    static ServerPlayer owner(Entity actor){
        if(actor instanceof ServerPlayer p)return p;
        if(actor instanceof OwnableEntity owned&&owned.getRootOwner() instanceof ServerPlayer p&&p.level()==actor.level())return p;
        return null;
    }
    private static boolean hire(Entity actor){
        return actor instanceof MercenaryEntity||actor instanceof OwnableEntity e&&e.getOwner() instanceof MercenaryEntity;
    }
    static String name(Entity actor){return actor.getName().getString();}
    private static String hp(float v){return v==(int)v?Integer.toString((int)v):String.format(Locale.ROOT,"%.2f",v);}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void critical(CriticalHitEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&enabled()&&e.isCriticalHit())critical.put(p,e.getTarget());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void before(LivingDamageEvent.Pre e){
        if(e.getEntity().level() instanceof ServerLevel&&enabled())health.put(e.getEntity(),e.getEntity().getHealth());
    }
    private static Entity attacker(DamageSource source,LivingEntity target){
        var caster=MercenaryPotions.owner(source.getDirectEntity());
        if(caster!=null)return caster;
        if(source.getEntity()!=null)return source.getEntity();
        var effect=source.is(DamageTypes.WITHER)?target.getEffect(MobEffects.WITHER):
                source.is(DamageTypes.MAGIC)?target.getEffect(MobEffects.POISON):null;
        if((Object)effect instanceof NegativePotionSkills.Credit marked&&marked.cosmicdungeon$playerDose()!=null){
            var dose=marked.cosmicdungeon$playerDose();
            var p=target.level().getServer().getPlayerList().getPlayer(dose.owner());
            if(p!=null&&p.level()==target.level()){
                var run=ClassSkills.run(p);
                if(run!=null&&run.runId()==dose.run())return p;
            }
        }
        return null;
    }
    @SubscribeEvent public static void damage(LivingDamageEvent.Post e){
        LivingEntity target=e.getEntity();
        if(!(target.level() instanceof ServerLevel)||!enabled())return;
        var before=health.remove(target);
        var source=e.getSource();Entity actor=attacker(source,target);
        ServerPlayer from=owner(actor),to=owner(target);
        if(from==null&&to==null)return;
        boolean crit=(actor!=null&&source.getDirectEntity()==actor&&critical.remove(actor)==target)
                ||source.getDirectEntity() instanceof AbstractArrow arrow&&arrow.isCritArrow();
        float amount=Math.max(0,e.getNewDamage());
        if(before!=null)amount=Math.min(amount,Math.max(0,before-target.getHealth()));
        if(amount>0&&from!=null&&target instanceof Enemy&&watching(from,ASSIST))
            contributors.computeIfAbsent(target,k->new HashMap<>()).put(from.getUUID(),target.tickCount);
        float blocked=e.getBlockedDamage(),absorbed=e.getReduction(Reduction.ABSORPTION);
        boolean resisted=e.getReduction(Reduction.MOB_EFFECTS)>0;
        if(amount<=0&&blocked<=0&&absorbed<=0&&!resisted)return;
        EnumSet<Feed> tags=EnumSet.noneOf(Feed.class);
        if(blocked>0)tags.add(BLOCK);
        if(absorbed>0)tags.add(ABSORB);
        if(resisted)tags.add(RESIST);
        if(crit)tags.add(CRITICAL);
        boolean poison=source.is(DamageTypes.MAGIC)&&target.hasEffect(MobEffects.POISON)&&source.getEntity()==null;
        if(poison||source.is(DamageTypes.WITHER)||source.is(DamageTypes.ON_FIRE))tags.add(DOT);
        String cause=poison?"Poison":source.getMsgId();
        String label=actor==null?cause:name(actor);
        String suffix=" for "+hp(amount)+" HP"+(blocked>0?" · "+hp(blocked)+" blocked":"")
                +(absorbed>0?" · "+hp(absorbed)+" absorbed":"")+(resisted?" · resisted":"")
                +(actor==null?"":" ["+cause+"]");
        String verb=crit?" critically hit ":" hit ";
        if(from!=null){
            if(from==actor)tags.add(target instanceof Enemy?HIT:OUTGOING);
            else tags.add(hire(actor)?HIRE_HIT:PET_HIT);
        }
        if(to!=null&&from==to)tags.add(to==target?INCOMING:hire(target)?HIRE_HURT:PET_HURT);
        String normal=label+verb+name(target)+suffix;
        if(from!=null){
            emit(from,(from==actor?"You":"Your "+label)+verb+(target==from?"you":name(target))+suffix,tags.toArray(Feed[]::new));
            if(to==null)party(from,normal,PARTY_HIT);
        }
        if(to!=null&&from!=to){
            tags.removeAll(EnumSet.of(HIT,OUTGOING,HIRE_HIT,PET_HIT));
            tags.add(to==target?(actor instanceof Enemy?HURT:INCOMING):hire(target)?HIRE_HURT:PET_HURT);
            if(actor==null)tags.add(ENVIRONMENT);
            emit(to,label+verb+(target==to?"you":"your "+name(target))+suffix,tags.toArray(Feed[]::new));
            if(from==null)party(to,normal,PARTY_HIT);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e){
        var dead=e.getEntity();
        if(!(dead.level() instanceof ServerLevel)||!enabled())return;
        Entity actor=attacker(e.getSource(),dead);
        var from=owner(actor);var to=owner(dead);
        var helpers=contributors.remove(dead);
        if(helpers!=null)for(var row:helpers.entrySet()){
            var helper=dead.level().getServer().getPlayerList().getPlayer(row.getKey());
            if(helper!=null&&helper!=from&&helper.level()==dead.level()&&dead.tickCount-row.getValue()<=100)
                emit(helper,"You helped defeat "+name(dead)+".",ASSIST);
        }
        if(from!=null&&from!=to)emit(from,(actor==from?"You":"Your "+name(actor))+" defeated "+name(dead)+".",
                actor==from?KILL:hire(actor)?HIRE_HIT:PET_KILL);
        if(to!=null){
            emit(to,(dead==to?"You":"Your "+name(dead))+" died.",dead==to?DEATH:hire(dead)?HIRE_DEATH:PET_DEATH);
            party(to,name(dead)+" died.",PARTY_DEATH);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void healed(LivingHealEvent e){
        LivingEntity target=e.getEntity();
        if(!(target.level() instanceof ServerLevel)||!enabled()||e.getAmount()<=0||!target.isAlive())return;
        var to=owner(target);var source=SkillPotions.current();
        float amount=Math.max(0,Math.min(target.getMaxHealth()-target.getHealth(),e.getAmount()));
        var tags=EnumSet.noneOf(Feed.class);
        if(amount<e.getAmount())tags.add(EXCESS);
        if(amount>0)tags.add(target==to?HEAL_RECEIVED:hire(target)?HIRE_HEAL:PET_HEAL);
        if(target.hasEffect(MobEffects.REGENERATION))tags.add(REGEN);
        String portion=" recovered "+hp(amount)+" HP"+(amount<e.getAmount()?" · "+hp(e.getAmount()-amount)+" overheal":"");
        if(source!=null&&amount>0){
            if(source.player()==to)tags.add(HEAL_DEALT);
            else emit(source.player(),"You healed "+name(target)+" for "+hp(amount)+" HP.",HEAL_DEALT);
        }
        if(to!=null){
            emit(to,(target==to?"You":"Your "+name(target))+portion,tags.toArray(Feed[]::new));
            if(amount>0)party(to,name(target)+portion,PARTY_HEAL);
        }
    }
    private static void effect(LivingEntity target,MobEffectInstance effect,Feed good,Feed bad){
        if(!(target instanceof ServerPlayer p)||!enabled()||effect==null)return;
        Feed f=effect.getEffect().value().getCategory()==MobEffectCategory.HARMFUL?bad:good;
        emit(p,f.title+" · "+effect.getEffect().value().getDisplayName().getString()+" "+(effect.getAmplifier()+1),f);
    }
    @SubscribeEvent public static void added(MobEffectEvent.Added e){
        boolean added=e.getOldEffectInstance()==null;
        effect(e.getEntity(),e.getEffectInstance(),added?BUFF:BUFF_RENEW,added?DEBUFF:DEBUFF_RENEW);
        if(e.getEntity() instanceof ServerPlayer p&&enabled()&&e.getEffectSource() instanceof MercenaryEntity m&&owner(m)!=p)
            emit(p,name(m)+" cast "+e.getEffectInstance().getEffect().value().getDisplayName().getString()+".",CAST);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void removed(MobEffectEvent.Remove e){
        effect(e.getEntity(),e.getEffectInstance(),BUFF_LOST,CLEANSE);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void expired(MobEffectEvent.Expired e){
        effect(e.getEntity(),e.getEffectInstance(),BUFF_EXPIRE,DEBUFF_EXPIRE);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void immunity(MobEffectEvent.Applicable e){
        if(e.getResult()==MobEffectEvent.Applicable.Result.DO_NOT_APPLY)effect(e.getEntity(),e.getEffectInstance(),IMMUNE,IMMUNE);
    }
}
