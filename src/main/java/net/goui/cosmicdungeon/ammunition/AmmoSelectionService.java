package net.goui.cosmicdungeon.ammunition;

import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.goui.cosmicdungeon.transaction.InventoryTransactionGuard;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.WeakHashMap;
import net.goui.cosmicdungeon.component.ModDataComponents;
import net.goui.cosmicdungeon.network.AmmoPayloads;
import net.goui.cosmicdungeon.playerclass.api.*;
import net.goui.cosmicdungeon.playerclass.d1.*;
import net.goui.cosmicdungeon.playerclass.skill.ClassSkills;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Event-driven, transient selection; no saved tags, inventory polling, stock mutation or creative grants. */
@EventBusSubscriber(modid="cosmicdungeon")
public final class AmmoSelectionService {
    private static final Map<ServerPlayer,State> STATES=new WeakHashMap<>();
    private static final class State {
        ItemStack selected=ItemStack.EMPTY;
        String context="";
        int hand=-1,slot=-1,lastCycle=Integer.MIN_VALUE,lastDenied=Integer.MIN_VALUE;
        long revision;
        boolean initialized;
        Reload reload;
    }
    private record Reload(ItemStack weapon, ItemStack ammunition, int hotbar) {}
    private AmmoSelectionService(){}
    private static int hand(ServerPlayer player,ItemStack weapon){
        if(player.getMainHandItem()==weapon)return 0;
        if(player.getOffhandItem()==weapon)return 1;
        return -1;
    }
    private static boolean usable(ServerPlayer p,ItemStack weapon){
        return p.isAlive()&&!p.isSpectator()&&AmmoChoices.weapon(weapon)&&ClassItemEquipmentGuard.canUse(p,weapon);
    }
    public static boolean permitted(ServerPlayer p,ItemStack weapon,ItemStack ammo){
        if(ammo.isEmpty()||!ClassItemEquipmentGuard.canUse(p,ammo))return false;
        if (!AmmoChoices.rocketAllowed(p, weapon, ammo)) return false;
        String id=D1AbilityIdentity.identify(ammo);
        if(ammo.has(ModDataComponents.D1_ABILITY.get())&&id==null)return false;
        if(D1ProjectileAccess.permission(p,ammo,id)==D1CombatRules.Ammunition.DENIED)return false;
        if(ClassItemUtil.hasAnyAttunementMetadata(ammo)){
            var run=ClassSkills.run(p);
            if(!ClassItemUtil.hasCompleteValidAttunement(ammo)
                    ||!ClassData.getClassId(p).equals(ClassItemUtil.getClassAttunement(ammo))
                    ||run==null||!run.dungeonId().equals("dungeon_"+ClassItemUtil.getDungeon(ammo)))return false;
        }
        return true;
    }
    private static State state(ServerPlayer p,int hand){
        var state=STATES.computeIfAbsent(p,ignored->new State());
        var run=ClassSkills.run(p);
        String context=p.level().dimension().location()+"|"+ClassData.getClassId(p)+"|"+(run==null?0:run.runId());
        if(!context.equals(state.context)||state.hand!=hand){
            if (state.reload != null) endReload(p, state, false);
            state.selected=ItemStack.EMPTY;state.initialized=false;state.context=context;state.hand=hand;
        }
        return state;
    }
    /** Native callers receive the real inventory reference, so native consumption remains authoritative. */
    public static ItemStack resolve(ServerPlayer p,ItemStack weapon,ItemStack nativeChoice,boolean cycle){
        int hand=hand(p,weapon);
        if(hand<0||!usable(p,weapon))return ItemStack.EMPTY;
        var state=state(p,hand);
        var choices=AmmoChoices.collect(p,weapon,stack->permitted(p,weapon,stack));
        if (state.reload != null && state.reload.weapon() == weapon) {
            // Never load an automatic fallback if the replacement was removed mid-draw.
            int index = AmmoChoices.index(choices, state.reload.ammunition());
            return index < 0 || !InventoryTransactionGuard.beforeCurrentInventoryAction(p)
                    ? ItemStack.EMPTY : choices.get(index).stack();
        }
        ItemStack wanted=state.initialized?state.selected:nativeChoice;
        var choice=AmmoChoices.select(choices,wanted,cycle);
        if(choice.stack().isEmpty()&&p.hasInfiniteMaterials()){
            var creative=((ProjectileWeaponItem)weapon.getItem()).getDefaultCreativeAmmo(p,weapon);
            if(permitted(p,weapon,creative))choice=new AmmoChoices.Choice(-1,creative);
        }
        boolean changed=!state.initialized||!AmmoChoices.same(state.selected,choice.stack());
        boolean fallback=state.initialized&&!state.selected.isEmpty()&&AmmoChoices.index(choices,state.selected)<0;
        if(changed||state.slot!=choice.slot()||cycle){
            int notice = cycle ? AmmoPayloads.CURRENT : changed ? (choice.stack().isEmpty()?2:fallback?3:1) : 0;
            state.selected=choice.stack().copyWithCount(choice.stack().isEmpty()?0:1);state.initialized=true;state.slot=choice.slot();
            PacketDistributor.sendToPlayer(p,new AmmoPayloads.View(++state.revision,hand,p.level().dimension().location(),
                    ClassData.getClassId(p),choice.slot(),state.selected,notice));
        }
        return choice.stack();
    }
    public static void cycle(ServerPlayer p,AmmoPayloads.Cycle request){
        var weapon=p.getItemInHand(request.hand()==0?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND);
        if(!usable(p,weapon)||p.containerMenu!=p.inventoryMenu||!p.containerMenu.getCarried().isEmpty()
                ||p.getInventory().getSelectedSlot()!=request.hotbar()
                ||!ItemStack.isSameItemSameComponents(weapon,request.weapon()))return;
        var state=state(p,request.hand());
        if((long)p.tickCount-state.lastCycle<4)return;
        state.lastCycle=p.tickCount;
        if (state.reload != null) {
            endReload(p, state, false);
            return;
        }
        if (weapon.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(weapon)) {
            switchLoaded(p, state, weapon);
            return;
        }
        // First cycle starts after the same native-priority type that ordinary loading would select.
        var choices=AmmoChoices.collect(p,weapon,stack->permitted(p,weapon,stack));
        ItemStack first=choices.isEmpty()?ItemStack.EMPTY:choices.getFirst().stack();
        resolve(p,weapon,first,true);
    }
    private static ItemStack firstLoaded(ItemStack weapon) {
        var charged = weapon.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        return charged.isEmpty() ? ItemStack.EMPTY : charged.getItems().getFirst();
    }

    private static void announce(ServerPlayer player, State state, ItemStack ammo, int notice) {
        PacketDistributor.sendToPlayer(player, new AmmoPayloads.View(++state.revision, state.hand,
                player.level().dimension().location(), ClassData.getClassId(player), -1, ammo, notice));
    }

    private static void switchLoaded(ServerPlayer player, State state, ItemStack weapon) {
        if (player.isUsingItem() || !InventoryTransactionGuard.beforeCurrentInventoryAction(player)
                || !loadedAllowed(player, weapon)) return;
        var charged = weapon.get(DataComponents.CHARGED_PROJECTILES);
        var loaded = firstLoaded(weapon);
        var identity = loaded.copy();
        // Native free shots are marked only after selection, so ignore that marker when cycling.
        identity.remove(DataComponents.INTANGIBLE_PROJECTILE);
        var choices = AmmoChoices.collect(player, weapon, stack -> permitted(player, weapon, stack));
        var replacement = AmmoChoices.select(choices, identity, true);
        if (replacement.stack().isEmpty() || AmmoChoices.same(identity, replacement.stack())) {
            announce(player, state, loaded, AmmoPayloads.LOADED);
            return;
        }
        if (!returnPaidRounds(player, charged)) {
            announce(player, state, loaded, AmmoPayloads.REFUND_FULL);
            return;
        }
        weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        state.selected = replacement.stack().copyWithCount(1);
        state.initialized = true;
        state.slot = replacement.slot();
        state.reload = new Reload(weapon, state.selected, player.getInventory().getSelectedSlot());
        var hand = state.hand == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        weapon.use(player.level(), player, hand);
        if (!player.isUsingItem() || player.getUseItem() != weapon) {
            endReload(player, state, false);
            return;
        }
        announce(player, state, ItemStack.EMPTY, AmmoPayloads.RELOADING);
    }

    /** Stage the complete refund before changing inventory or unloading any shot. */
    private static boolean returnPaidRounds(ServerPlayer player, ChargedProjectiles charged) {
        var paid = charged.getItems().stream().filter(s -> !s.isEmpty() && !s.has(DataComponents.INTANGIBLE_PROJECTILE)).toList();
        if (paid.isEmpty()) return true;
        var inventory = player.getInventory();
        int mainSlots = inventory.getNonEquipmentItems().size();
        var image = new SimpleContainer(mainSlots + (player.getOffhandItem().isEmpty() ? 0 : 1));
        for (int i = 0; i < image.getContainerSize(); i++) {
            image.setItem(i, inventory.getItem(i == mainSlots ? 40 : i).copy());
        }
        for (var round : paid) {
            if (round.getCount() > round.getMaxStackSize() || !image.addItem(round).isEmpty()) return false;
        }
        for (int i = 0; i < image.getContainerSize(); i++) {
            int slot = i == mainSlots ? 40 : i;
            var current = inventory.getItem(slot);
            var returned = image.getItem(i);
            if (returned.getCount() <= current.getCount()) continue;
            if (current.isEmpty()) inventory.setItem(slot, returned);
            else current.setCount(returned.getCount());
        }
        inventory.setChanged();
        return true;
    }

    private static boolean reloadContext(ServerPlayer player, State state) {
        var reload = state.reload;
        var weapon = reload.weapon();
        var run = ClassSkills.run(player);
        String context = player.level().dimension().location() + "|" + ClassData.getClassId(player) + "|" + (run == null ? 0 : run.runId());
        return context.equals(state.context) && player.isUsingItem() && player.getUseItem() == weapon
                && hand(player, weapon) == state.hand && player.getInventory().getSelectedSlot() == reload.hotbar()
                && usable(player, weapon) && player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty();
    }

    private static void endReload(ServerPlayer player, State state, boolean loaded) {
        var reload = state.reload;
        if (reload == null) return;
        state.reload = null;
        if (player.isUsingItem() && player.getUseItem() == reload.weapon()) player.stopUsingItem();
        announce(player, state, loaded ? firstLoaded(reload.weapon()) : ItemStack.EMPTY,
                loaded ? AmmoPayloads.LOADED : AmmoPayloads.UNLOADED);
    }

    @SubscribeEvent public static void beforeDraw(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var state = STATES.get(player);
        if (state != null && state.reload != null && !reloadContext(player, state)) {
            boolean drawingReplacement = event.getItem() == state.reload.weapon();
            endReload(player, state, false);
            if (drawingReplacement) event.setDuration(0);
        }
    }

    @SubscribeEvent public static void release(LivingEntityUseItemEvent.Stop event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var state = STATES.get(player);
        if (state != null && state.reload != null) endReload(player, state, CrossbowItem.isCharged(state.reload.weapon()));
    }

    @SubscribeEvent public static void afterTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var state = STATES.get(player);
        if (state == null || state.reload == null) return;
        var weapon = state.reload.weapon();
        if (CrossbowItem.isCharged(weapon)) endReload(player, state, true);
        else if (!player.isUsingItem() || player.getUseItem() != weapon || hand(player, weapon) != state.hand
                || player.getInventory().getSelectedSlot() != state.reload.hotbar()
                || player.getTicksUsingItem() > CrossbowItem.getChargeDuration(weapon, player) + 1) {
            endReload(player, state, false);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void projectile(LivingGetProjectileEvent event){
        if(event.getEntity() instanceof ServerPlayer p&&AmmoChoices.weapon(event.getProjectileWeaponItemStack()))
            event.setProjectileItemStack(resolve(p,event.getProjectileWeaponItemStack(),event.getProjectileItemStack(),false));
    }
    public static boolean loadedAllowed(ServerPlayer p,ItemStack weapon){
        boolean allowed=usable(p,weapon)&&weapon.getOrDefault(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES,
                net.minecraft.world.item.component.ChargedProjectiles.EMPTY).getItems().stream().allMatch(ammo->permitted(p,weapon,ammo));
        if(!allowed){
            var state=state(p,Math.max(0,hand(p,weapon)));
            if((long)p.tickCount-state.lastDenied>=20){
                state.lastDenied=p.tickCount;
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("Loaded ammunition is unavailable to your current class or run."),true);
            }
        }
        return allowed;
    }
    public static void afterDraw(ServerPlayer player,ItemStack weapon){
        resolve(player,weapon,ItemStack.EMPTY,false);
    }
    /** Invalidate across round trips even when no weapon is queried in the intervening context. */
    public static void invalidate(ServerPlayer player){
        var state=STATES.get(player);
        if(state!=null){
            endReload(player, state, false);
            state.context="";state.initialized=false;
        }
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event){
        if(event.getEntity() instanceof ServerPlayer p)invalidate(p);
    }
    public static void clear(ServerPlayer player){
        State previous = STATES.remove(player);
        if (previous != null && previous.reload != null && player.getUseItem() == previous.reload.weapon()) player.stopUsingItem();
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getEntity() instanceof ServerPlayer p)clear(p);
    }
    @SubscribeEvent public static void clone(PlayerEvent.Clone event){
        if(event.getOriginal() instanceof ServerPlayer p)clear(p);
        if(event.getEntity() instanceof ServerPlayer p)clear(p);
    }
}
