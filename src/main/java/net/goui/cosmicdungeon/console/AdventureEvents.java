package net.goui.cosmicdungeon.console;

import net.goui.cosmicdungeon.dungeon.DungeonLifecycleService;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.TamableAnimal;
import net.goui.cosmicdungeon.mercenary.MercenaryEntity;
import net.minecraft.world.entity.projectile.ThrownSplashPotion;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.*;
import static net.goui.cosmicdungeon.console.Feed.*;
import static net.goui.cosmicdungeon.console.ConsoleEvents.*;

@EventBusSubscriber(modid="cosmicdungeon")
public final class AdventureEvents {
    private AdventureEvents(){}
    @SubscribeEvent public static void pickup(ItemEntityPickupEvent.Post e){
        if(!(e.getPlayer() instanceof ServerPlayer p)||!watching(p))return;
        var stack=e.getOriginalStack();int n=stack.getCount()-e.getCurrentStack().getCount();
        if(n>0)emit(p,"Picked up "+n+" × "+stack.getHoverName().getString()+".",PICKUP);
        if(n>0&&p.getInventory().getFreeSlot()<0)emit(p,"No empty inventory slots.",FULL);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void drop(ItemTossEvent e){
        if(!(e.getPlayer() instanceof ServerPlayer p)||!watching(p))return;
        var stack=e.getEntity().getItem();
        emit(p,"Dropped "+stack.getCount()+" × "+stack.getHoverName().getString()+".",DROP);
    }
    @SubscribeEvent public static void broken(PlayerDestroyItemEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&watching(p)&&e.getOriginal().isDamageableItem())
            emit(p,e.getOriginal().getHoverName().getString()+" broke.",BREAK);
    }
    @SubscribeEvent public static void equipment(LivingEquipmentChangeEvent e){
        if(!(e.getEntity().level() instanceof ServerLevel)||!enabled())return;
        var a=e.getFrom();var b=e.getTo();
        if(e.getEntity() instanceof MercenaryEntity hire&&a.isDamageableItem()&&b.is(a.getItem())
                &&b.getDamageValue()<a.getDamageValue())
            emit(CombatEvents.owner(hire),CombatEvents.name(hire)+" · "+b.getHoverName().getString()+" recovered durability.",HIRE_REPAIR);
        if(!(e.getEntity() instanceof ServerPlayer p)||!watching(p))return;
        if(a.isDamageableItem()&&b.is(a.getItem())&&b.getDamageValue()!=a.getDamageValue())
            emit(p,b.getHoverName().getString()+" · "+(b.getMaxDamage()-b.getDamageValue())+"/"+b.getMaxDamage()+" durability.",DURABILITY);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void xp(PlayerXpEvent.XpChange e){
        if(e.getEntity() instanceof ServerPlayer p&&watching(p)&&e.getAmount()!=0)
            emit(p,(e.getAmount()>0?"+":"")+e.getAmount()+" XP.",XP);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void level(PlayerXpEvent.LevelChange e){
        if(e.getEntity() instanceof ServerPlayer p&&watching(p)&&e.getLevels()!=0)
            emit(p,(e.getLevels()>0?"+":"")+e.getLevels()+" levels.",LEVEL);
    }
    @SubscribeEvent public static void earned(AdvancementEvent.AdvancementEarnEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&watching(p))
            e.getAdvancement().value().display().ifPresent(display->emit(p,"Achievement · "+display.getTitle().getString(),ACHIEVEMENT));
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&watching(p))emit(p,"You respawned.",RESPAWN);
    }
    @SubscribeEvent public static void entered(PlayerEvent.PlayerChangedDimensionEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!watching(p))return;
        var run=DungeonLifecycleService.findActiveRunForPlayer(p).orElse(null);
        if(run!=null&&run.containsDimension(e.getTo())){
            if(run.containsDimension(e.getFrom()))emit(p,"Entered another dungeon area.",RIFT);
            else emit(p,"Entered the dungeon.",ENTRY);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void birth(BabyEntitySpawnEvent e){
        if(!(e.getParentA().level() instanceof ServerLevel)||!enabled()||e.getChild()==null)return;
        var owner=CombatEvents.owner(e.getParentA());
        if(owner!=null)emit(owner,"Your pets bred a "+CombatEvents.name(e.getChild())+".",BREED);
    }
    private static final java.util.Map<TamableAnimal,ServerPlayer> returning=new java.util.WeakHashMap<>();
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void petBefore(EntityTickEvent.Pre e){
        if(!(e.getEntity() instanceof TamableAnimal pet)||!(pet.level() instanceof ServerLevel)||!enabled())return;
        if(pet.getOwner() instanceof ServerPlayer p&&pet.distanceToSqr(p)>=144&&watching(p,REGROUP))
            returning.put(pet,p);
    }
    @SubscribeEvent public static void petAfter(EntityTickEvent.Post e){
        if(!(e.getEntity() instanceof TamableAnimal pet)||!(pet.level() instanceof ServerLevel)||returning.isEmpty())return;
        var owner=returning.remove(pet);
        if(owner!=null&&owner.level()==pet.level()&&pet.distanceToSqr(owner)<36)
            emit(owner,"Your "+CombatEvents.name(pet)+" regrouped with you.",REGROUP);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void rescue(LivingUseTotemEvent e){
        if(e.getEntity() instanceof TamableAnimal pet&&pet.level() instanceof ServerLevel&&enabled())
            emit(CombatEvents.owner(pet),"Your "+CombatEvents.name(pet)+" was saved by a totem.",RESCUE);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void summon(EntityJoinLevelEvent e){
        if(e.getLevel() instanceof ServerLevel&&enabled()&&!e.loadedFromDisk()
                &&e.getEntity() instanceof ThrownSplashPotion shot&&shot.getOwner() instanceof MercenaryEntity m)
            emit(CombatEvents.owner(m), CombatEvents.name(m)+" threw "+shot.getItem().getHoverName().getString()+".",CAST);
        if(e.getLevel() instanceof ServerLevel&&enabled()&&!e.loadedFromDisk()
                &&e.getEntity() instanceof TamableAnimal pet&&pet.tickCount==0&&!pet.isBaby()){
            var p=CombatEvents.owner(pet);
            if(p!=null)emit(p,"Your "+CombatEvents.name(pet)+" appeared.",SUMMON);
        }
    }
}
