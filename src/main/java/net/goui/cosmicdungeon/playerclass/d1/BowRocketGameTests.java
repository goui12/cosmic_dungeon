package net.goui.cosmicdungeon.playerclass.d1;

import it.unimi.dsi.fastutil.ints.IntList;
import java.util.*;
import net.goui.cosmicdungeon.item.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;

/** Exercise the native hand-use and bow paths for vanilla, authored and registered rockets. */
public final class BowRocketGameTests {
    private BowRocketGameTests(){}
    private static ItemStack authored(String name,int stars,int flight){
        var rocket=new ItemStack(Items.FIREWORK_ROCKET,3);
        rocket.set(DataComponents.CUSTOM_NAME,Component.literal(name));
        rocket.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("Authored rocket lore"))));
        var burst=new FireworkExplosion(FireworkExplosion.Shape.STAR,IntList.of(0x123456,0xabcdef),
                IntList.of(0x445566),true,true);
        rocket.set(DataComponents.FIREWORKS,new Fireworks(flight,Collections.nCopies(stars,burst)));
        CustomData.update(DataComponents.CUSTOM_DATA,rocket,t->t.putString("future_rocket_field","preserved"));
        return rocket;
    }
    private static List<Projectile> projectiles(CosmicSpawnerGameTests.Fixture f){
        return f.level.getEntitiesOfClass(Projectile.class,new AABB(f.origin,f.origin).inflate(4),
                p->p.getOwner()==f.player);
    }
    private static ItemStack bow(CosmicSpawnerGameTests.Fixture f,boolean infinity){
        var bow=new ItemStack(Items.BOW);
        if(infinity)bow.enchant(f.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.INFINITY),1);
        return bow;
    }
    private static Projectile fire(CosmicSpawnerGameTests.Fixture f,ItemStack bow,ItemStack ammo,boolean offhand){
        f.player.stopUsingItem();f.player.getInventory().clearContent();
        projectiles(f).forEach(Projectile::discard);
        f.player.setItemInHand(InteractionHand.MAIN_HAND,bow);
        if(offhand)f.player.setItemInHand(InteractionHand.OFF_HAND,ammo);
        else f.player.getInventory().setItem(9,ammo);
        f.check(bow.use(f.level,f.player,InteractionHand.MAIN_HAND).consumesAction()
                &&f.player.isUsingItem(),"Native bow starts drawing the actual available ammunition");
        boolean fired=bow.getItem().releaseUsing(bow,f.level,f.player,bow.getUseDuration(f.player)-20);
        f.player.stopUsingItem();
        var projectiles=projectiles(f);
        f.check(fired&&projectiles.size()==1,"Full native draw spawns exactly one projectile");
        f.check(bow.getDamageValue()==1,"Native bow durability remains one per shot");
        return projectiles.getFirst();
    }
    private static void rocket(CosmicSpawnerGameTests.Fixture f,ItemStack ammo,boolean infinity,boolean offhand){
        f.player.stopUsingItem();
        f.player.getInventory().clearContent();
        var before = ammo.copy();
        var bow = bow(f, infinity);
        f.player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        if (offhand) f.player.setItemInHand(InteractionHand.OFF_HAND, ammo);
        else f.player.getInventory().setItem(9, ammo);
        f.check(f.player.getProjectile(bow).isEmpty()
                        && !bow.use(f.level, f.player, InteractionHand.MAIN_HAND).consumesAction()
                        && !bow.getItem().releaseUsing(bow, f.level, f.player, bow.getUseDuration(f.player) - 20),
                "A bow cannot select or shoot a rocket, including with Infinity");
        var hand = offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        f.player.getInventory().clearContent();
        f.player.setItemInHand(hand, ammo);
        var hit = new net.minecraft.world.phys.BlockHitResult(f.origin, net.minecraft.core.Direction.UP,
                f.player.blockPosition(), false);
        var click = new net.minecraft.world.item.context.UseOnContext(f.player, hand, hit);
        f.check(!ammo.getItem().useOn(click).consumesAction(), "Using a rocket against a block is disabled");
        f.player.startFallFlying();
        try {
            f.check(!ammo.use(f.level, f.player, hand).consumesAction(), "Using a rocket to boost Elytra is disabled");
        } finally {
            f.player.stopFallFlying();
        }
        f.check(ItemStack.matches(before, ammo) && projectiles(f).isEmpty() && bow.getDamageValue() == 0,
                "Denied actions retain rocket count, all authored components and bow durability");
    }
    private static void hiredCrossbow(CosmicSpawnerGameTests.Fixture f) {
        var target = net.minecraft.world.entity.EntityType.ZOMBIE.create(f.level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        target.setPos(f.origin.add(3, 0, 0));
        target.setNoAi(true);
        var area = new AABB(f.origin, f.origin).inflate(4);
        var merc = f.merc;
        try {
            f.check(f.level.addFreshEntity(target), "Crossbow test target spawned");
            f.check(merc.getMainHandItem().is(Items.CROSSBOW), "New Pyroclast hire carries a crossbow");
            merc.tickCount = Math.floorMod(-merc.getId(), 10);
            var chargeBefore = stock(merc);
            int[] attempts = { 0 };
            java.util.function.Consumer<net.neoforged.neoforge.event.entity.EntityJoinLevelEvent> veto = event -> {
                if (event.getEntity() instanceof FireworkRocketEntity rocket && rocket.getOwner() == merc) {
                    attempts[0]++;
                    event.setCanceled(true);
                }
            };
            var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
            bus.addListener(veto);
            try {
                new net.goui.cosmicdungeon.mercenary.MercenaryBrain().tick(merc, f.level);
                f.check(attempts[0] == 1 && stock(merc) == chargeBefore && !merc.swinging
                                && merc.getMainHandItem().getDamageValue() == 0
                                && !CrossbowItem.isCharged(merc.getMainHandItem()),
                        "Canceled rocket spawn preserves generated stock and weapon wear without a successful swing");
            } finally {
                bus.unregister(veto);
            }
            new net.goui.cosmicdungeon.mercenary.MercenaryBrain().tick(merc, f.level);
            var fired = f.level.getEntitiesOfClass(FireworkRocketEntity.class, area, rocket -> rocket.getOwner() == merc);
            f.check(fired.size() == 1 && stock(merc) == chargeBefore - 1 && fired.getFirst().getItem().is(ModItems.CINDERBITE.get())
                            && merc.getMainHandItem().getDamageValue() == 3
                            && !CrossbowItem.isCharged(merc.getMainHandItem()),
                    "Hired Pyroclast fires its generated Cinderbite through the actual crossbow");
            f.check(merc.getUUID().toString().equals(fired.getFirst().getPersistentData().getStringOr(
                            net.goui.cosmicdungeon.mercenary.MercenaryPotions.SOURCE, "")),
                    "Native crossbow shot retains mercenary attribution");
        } finally {
            f.level.getEntitiesOfClass(FireworkRocketEntity.class, area, rocket -> rocket.getOwner() == merc)
                    .forEach(Projectile::discard);
            target.discard();
        }
    }

    private static int stock(net.goui.cosmicdungeon.mercenary.MercenaryEntity merc) {
        var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
                net.minecraft.util.ProblemReporter.DISCARDING, merc.registryAccess());
        merc.addAdditionalSaveData(out);
        return out.buildResult().getCompoundOrEmpty("mercenary_fireworks").getIntOr("count", -1);
    }

    public static void loading(GameTestHelper helper){
        try(var f=new CosmicSpawnerGameTests.Fixture(helper,Long.MAX_VALUE-181)){
            try{
                hiredCrossbow(f);
                rocket(f,new ItemStack(Items.FIREWORK_ROCKET,3),false,true);
                rocket(f,authored("Cinderkiss",1,3),false,false);
                rocket(f,authored("Cinderbite",4,2),true,false);
                rocket(f,authored("Cindermaul",5,1),false,true);
                rocket(f,new ItemStack(ModItems.CINDERBITE.get(),3),false,false);
                rocket(f,new ItemStack(ModItems.CINDERMAUL.get(),3),true,false);
                var arrows=new ItemStack(Items.ARROW,3);
                f.check(fire(f,bow(f,false),arrows,false) instanceof AbstractArrow&&arrows.getCount()==2,
                        "Ordinary arrows still follow native projectile creation and consumption");
                arrows=new ItemStack(Items.ARROW,3);
                f.check(fire(f,bow(f,true),arrows,false) instanceof AbstractArrow&&arrows.getCount()==3,
                        "Infinity still preserves native ordinary arrows");
            }finally{
                f.player.stopUsingItem();projectiles(f).forEach(Projectile::discard);
                clearPlayerCaches(f);
            }
        }
        helper.succeed();
    }
    private static void clearPlayerCaches(CosmicSpawnerGameTests.Fixture f){
        // Native bow awardStat lazily creates these owned fixture caches; remove only this UUID.
        try{
            for(String name:List.of("stats","advancements")){
                var field=PlayerList.class.getDeclaredField(name);field.setAccessible(true);
                var map=(Map<?,?>)field.get(f.level.getServer().getPlayerList());
                if(map.get(f.player.getUUID()) instanceof net.minecraft.server.PlayerAdvancements progress)
                    progress.stopListening();
                map.remove(f.player.getUUID());
            }
        }catch(ReflectiveOperationException error){throw new IllegalStateException("Bow fixture cleanup",error);}
    }
}
