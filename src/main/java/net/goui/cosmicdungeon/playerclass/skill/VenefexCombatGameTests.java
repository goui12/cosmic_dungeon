package net.goui.cosmicdungeon.playerclass.skill;

import com.mojang.authlib.GameProfile;
import java.util.*;
import net.goui.cosmicdungeon.crafting.*;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData;
import net.goui.cosmicdungeon.entity.ModEntities;
import net.goui.cosmicdungeon.mercenary.*;
import net.goui.cosmicdungeon.playerclass.api.ClassData;
import net.goui.cosmicdungeon.playerclass.skill.ChargedClassGameTests.Fixture;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ThrownSplashPotion;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Native Venefex projectile, targeting and recipe checks in the structure's ticking chunk. */
public final class VenefexCombatGameTests {
    private VenefexCombatGameTests() {}

    private static void impact(Fixture f, ItemStack stack, HitResult hit) {
        var shot = new ThrownSplashPotion(f.level, f.player, stack.copy());
        shot.setPos(hit.getLocation());
        f.entities.add(shot);
        f.check(f.level.addFreshEntity(shot), "Projectile passes the actual launch and owner checks");
        shot.onHitAsPotion(f.level, shot.getItem(), hit);
        shot.discard();
    }

    private static BlockHitResult floor(Vec3 pos) {
        return new BlockHitResult(pos, Direction.UP, BlockPos.containing(pos).below(), false);
    }

    public static void splashPoison(GameTestHelper h) {
        try (var f = new Fixture(h, Long.MAX_VALUE - 19101, "venefex")) {
            var origin = f.origin.add(-2, 0, 0);
            f.player.setPos(origin.add(-1, 0, 0));
            var ally = FakePlayerFactory.get(f.level, new GameProfile(UUID.randomUUID(), "PoisonAlly"));
            var data = ally.getPersistentData().getCompoundOrEmpty(ClassData.ROOT_TAG).copy();
            data.putString(ClassData.KEY_CLASS_ID, "dragoon");
            ally.getPersistentData().put(ClassData.ROOT_TAG, data);
            ally.setPos(origin.add(0, 0, -2));
            var scoreboard = f.level.getScoreboard();
            var team = scoreboard.addPlayerTeam("p" + UUID.randomUUID().toString().substring(0, 12));
            var wall = new LinkedHashMap<BlockPos, BlockState>();
            try {
                f.players.put(ally.getUUID(), ally);
                f.level.addNewPlayer(ally);
                var contract = new MercenaryContract(UUID.randomUUID(), f.player.getUUID(), "bogatyr", 3, 50);
                f.runs.put(f.run, new DungeonRunRegistryData.RunRecord(f.run, "dungeon_1", "minecraft:overworld", 0,
                        List.of(f.level.dimension().location().toString()), 1, "ACTIVE", "", 0,
                        List.of(f.player.getUUID(), ally.getUUID()), List.of(), List.of()).withMercenaries(List.of(contract)));
                var merc = new MercenaryEntity(ModEntities.MERCENARY.get(), f.level);
                merc.initialize(f.run, contract);
                merc.setNoAi(true);
                merc.setPos(origin.add(1, 0, -1));
                f.entities.add(merc);
                f.check(f.level.addFreshEntity(merc) && MercenaryBrain.hirer(merc) == f.player,
                        "The party's mercenary is alive and admitted");
                var pet = f.mob(EntityType.WOLF, -4);
                pet.setTame(true, true);
                pet.setOwnerReference(EntityReference.of(ally.getUUID()));
                var friendly = f.mob(EntityType.CREEPER, -5);
                scoreboard.addPlayerToTeam(f.player.getScoreboardName(), team);
                scoreboard.addPlayerToTeam(friendly.getScoreboardName(), team);
                f.check(ClassSkills.ally(ally, f.player) && ClassSkills.ally(pet, f.player) && friendly.isAlliedTo(f.player),
                        "Party teammate, owned wolf and team-allied monster are actual allies");
                var passive = f.mob(EntityType.COW, 0);
                var direct = f.mob(EntityType.CREEPER, -2);
                var edge = f.mob(EntityType.CREEPER, 6);
                var outside = f.mob(EntityType.CREEPER, 6.01);
                var corner = f.mob(EntityType.CREEPER, 4);
                corner.setPos(origin.add(6, 0, -6));
                var above = f.mob(EntityType.CREEPER, -2);
                above.setPos(origin.add(0, 6, 0));
                var tooHigh = f.mob(EntityType.CREEPER, -2);
                tooHigh.setPos(origin.add(0, 8.01, 0));
                var hidden = f.mob(EntityType.CREEPER, -2);
                hidden.setPos(origin.add(0, 0, 3));
                var protectedTargets = List.of(f.player, ally, merc, pet, friendly, passive, outside, corner, tooHigh);
                var visibleSet = f.level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(9));
                f.check(visibleSet.containsAll(protectedTargets) && visibleSet.containsAll(List.of(direct, edge, above, hidden)),
                        "All controls are queryable, including the target 8.01 blocks away");
                for (int y = 0; y <= 2; y++) {
                    var pos = BlockPos.containing(origin).offset(0, y, 2);
                    var previous = f.level.getBlockState(pos);
                    f.check(previous.isAir(), "Temporary barrier starts in empty fixture space");
                    wall.put(pos, previous);
                    f.check(f.level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()), "Stone blocks the impact ray");
                }
                var poison = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.POISON);
                var mixture = poison.copy();
                mixture.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
                        new PotionContents(Potions.POISON).withEffectAdded(
                                new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 200)));
                impact(f, mixture, new EntityHitResult(direct));
                f.check(direct.hasEffect(MobEffects.WEAKNESS) && !edge.hasEffect(MobEffects.WEAKNESS)
                                && edge.hasEffect(MobEffects.POISON) && !hidden.hasEffect(MobEffects.POISON)
                                && !hidden.hasEffect(MobEffects.WEAKNESS) && !ally.hasEffect(MobEffects.WEAKNESS),
                        "Extra custom effects must not acquire the wider radius");
                for (var target : visibleSet) {
                    if (!f.entities.contains(target)) continue;
                    target.removeEffect(MobEffects.POISON);
                    target.removeEffect(MobEffects.WEAKNESS);
                }
                impact(f, poison, new EntityHitResult(direct));
                f.check(direct.hasEffect(MobEffects.POISON) && edge.hasEffect(MobEffects.POISON),
                        "Direct target and visible enemy exactly eight blocks from impact are poisoned together");
                f.check(direct.getEffect(MobEffects.POISON).getAmplifier()==1 &&
                        edge.getEffect(MobEffects.POISON).getAmplifier()==1,"Splash Poison I becomes II across its radius");
                f.check(above.hasEffect(MobEffects.POISON), "Poison reaches a visible enemy six blocks overhead");
                f.check(!hidden.hasEffect(MobEffects.POISON), "A stone wall stops poison at three blocks");
                for (var target : protectedTargets)
                    f.check(!target.hasEffect(MobEffects.POISON), "Poison excludes " + target.getType() + " at " + target.position());
                wall.forEach((pos, state) -> f.level.setBlockAndUpdate(pos, state));
                wall.clear();
                impact(f, poison, floor(origin));
                f.check(hidden.hasEffect(MobEffects.POISON), "A floor splash reaches the same enemy once the wall is gone");
                impact(f, poison, new EntityHitResult(ally));
                f.check(!ally.hasEffect(MobEffects.POISON), "A direct impact cannot bypass teammate protection");
            } finally {
                wall.forEach((pos, state) -> f.level.setBlockAndUpdate(pos, state));
                scoreboard.removePlayerTeam(team);
                f.level.removePlayerImmediately(ally, Entity.RemovalReason.DISCARDED);
                f.players.remove(ally.getUUID());
            }
        }
        h.succeed();
    }

    private static ItemStack throwable(Fixture f, String targetId) {
        var catalog = PotionCrafting.catalog(f.player);
        var ordinary = catalog.target("minecraft:harming_splash");
        var direct = catalog.target(targetId);
        f.check(ordinary != null && direct != null && !ordinary.equals(direct)
                        && direct.classes().equals(Set.of("venefex")) && direct.container() == Items.SPLASH_POTION,
                "Throwable Harm and ordinary Splash Harming are separate Venefex choices");
        var routes = catalog.routes(ordinary).stream().map(r -> new PotionRecipeCatalog.Route(
                direct, r.inputPotion(), r.inputContainer(), r.ingredients())).toList();
        f.check(!routes.isEmpty() && catalog.routes(direct).equals(routes),
                "Each Splash Harming route, reagent order and step count also applies to Throwable Harm");
        var planner = new PotionRecipeSelection(catalog);
        for (int charges : List.of(0, BrewingFuel.PER_POWDER - 1)) {
            var cost = planner.closest(ordinary.id(), Map.of(), charges);
            f.check(cost != null, "Ordinary Harming has an obtainable route");
            var exact = cost.requirements();
            var comparison = planner.choose(direct.id(), exact, charges);
            f.check(comparison != null && comparison.requirements().equals(exact) && comparison.fuel().equals(cost.fuel())
                            && planner.capacity(direct.id(), exact, charges) == 1,
                    "Exactly one Splash Harming budget produces one Throwable Harm with identical fuel costs");
            for (var ingredient : exact.keySet()) {
                var shortByOne = new HashMap<>(exact);
                shortByOne.merge(ingredient, -1, Integer::sum);
                f.check(planner.choose(ordinary.id(), shortByOne, charges) == null
                                && planner.choose(direct.id(), shortByOne, charges) == null,
                        "Both recipes reject the same missing prerequisite: " + ingredient);
            }
        }
        return PotionStacks.crafted(PotionContents.createItemStack(direct.container(), direct.potion()));
    }

    public static void throwableHarm(GameTestHelper h, String targetId) {
        try (var f = new Fixture(h, Long.MAX_VALUE - 19102, "venefex")) {
            var potion = throwable(f, targetId);
            var direct = f.mob(EntityType.CREEPER, 4);
            var neighbor = f.mob(EntityType.CREEPER, 5);
            float first = direct.getHealth(), second = neighbor.getHealth();
            impact(f, potion, floor(direct.position()));
            f.check(direct.getHealth() == first && neighbor.getHealth() == second
                            && SignatureSkills.playerProgress(f.player, SignatureSkill.NEGATIVE_POTIONS) == 0,
                    "A block impact beside two enemies damages nobody and earns no credit");
            impact(f, potion, new EntityHitResult(direct));
            float damage = first - direct.getHealth();
            f.check(damage > 0 && neighbor.getHealth() == second
                            && SignatureSkills.playerProgress(f.player, SignatureSkill.NEGATIVE_POTIONS) == 1,
                    "Only the direct hit loses health and one successful launch earns one credit");
            direct.invulnerableTime = neighbor.invulnerableTime = 0;
            impact(f, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HARMING), new EntityHitResult(direct));
            float base = first - damage - direct.getHealth();
            f.check(base > 0 && damage == 2 * base && neighbor.getHealth() < second,
                    "Throwable damage doubles the ordinary direct hit and ordinary Harming retains splash");
        }
        h.succeed();
    }
}
