package net.goui.cosmicdungeon.achievement.tutorial;

import java.util.List;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.achievement.CosmicAchievementIds;
import net.goui.cosmicdungeon.achievement.CosmicAdvancementUtil;
import net.goui.cosmicdungeon.achievement.plantflags.PlantFlagData;
import net.goui.cosmicdungeon.block.ModBlocks;
import net.goui.cosmicdungeon.dungeon.DungeonLifecycleService;
import net.goui.cosmicdungeon.dungeon.d1.WatsonOutcome;
import net.goui.cosmicdungeon.npc.tamsin.TamsinService;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;

/** Personal, lifetime tutorial milestones. Team Bloom and flag awards remain independent. */
@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class TutorialAchievements {
    public static final ResourceLocation ROOT = id("root");
    public static final ResourceLocation TAMSIN = id("tamsin");
    public static final ResourceLocation SPAWNER = id("destroy_spawner");
    public static final ResourceLocation ONE_OF_SIX = id("one_of_six");
    public static final ResourceLocation ONE_OF_MANY = id("one_of_many");
    public static final ResourceLocation FIRST_FLAG = id("first_flag");
    public static final ResourceLocation SUCCESS = id("success");
    public static final ResourceLocation FAILURE = id("failure");
    public static final ResourceLocation MERCHANT = id("merchant");

    /** The gallery uses two parallel cells for alternative endings and joins them at the following row. */
    public static final List<List<ResourceLocation>> PATH = List.of(
            List.of(TAMSIN), List.of(SPAWNER), List.of(ONE_OF_SIX), List.of(ONE_OF_MANY),
            List.of(FIRST_FLAG), List.of(SUCCESS, FAILURE), List.of(MERCHANT));

    private TutorialAchievements() {}

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "tutorial/" + name);
    }

    private static boolean earned(ServerPlayer player, ResourceLocation id) {
        var holder = player.level().getServer().getAdvancements().get(id);
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static void grant(ServerPlayer player, ResourceLocation id) {
        if (!(player instanceof FakePlayer)) CosmicAdvancementUtil.grant(player, id);
    }

    public static boolean hasFirstBloom(ServerPlayer player) { return earned(player, ONE_OF_SIX); }
    public static boolean hasPlantedFlag(ServerPlayer player) { return earned(player, FIRST_FLAG); }
    public static boolean hasOutcome(ServerPlayer player, boolean success) { return earned(player, success ? SUCCESS : FAILURE); }

    public static void spokeToTamsin(ServerPlayer player) { grant(player, TAMSIN); }
    public static void brokeSpawner(ServerPlayer player) { grant(player, SPAWNER); }
    public static void plantedFlag(ServerPlayer player) { grant(player, FIRST_FLAG); }
    public static void outcome(ServerPlayer player, boolean success) { grant(player, success ? SUCCESS : FAILURE); }
    public static void traded(ServerPlayer player) { grant(player, MERCHANT); }

    public static boolean dungeonVillager(ServerPlayer player, Entity merchant) {
        return merchant instanceof Villager && merchant.level() == player.level()
                && DungeonLifecycleService.findActiveRunForPlayer(player)
                    .filter(run -> run.instanceSlot() > 0 && run.containsDimension(player.level().dimension())
                            && !run.isCompletionExited(player.getUUID()))
                    .isPresent();
    }

    @SubscribeEvent
    public static void vanillaTrade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && dungeonVillager(player, event.getAbstractVillager()))
            traded(player);
    }

    @SubscribeEvent
    public static void pickedUp(ItemEntityPickupEvent.Post event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        ItemStack original = event.getOriginalStack();
        if (original.is(ModBlocks.LESSER_BLOOM_ITEM.get())) {
            if (hasFirstBloom(player)) grant(player, ONE_OF_MANY);
        } else if (WatsonOutcome.BLOOMS.contains(BuiltInRegistries.ITEM.getKey(original.getItem()).toString())) {
            grant(player, ONE_OF_SIX);
        }
    }

    @SubscribeEvent
    public static void restorePersonalHistory(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        if (TamsinService.accepted(player)) spokeToTamsin(player);
        if (!earned(player, SPAWNER) && player.getStats().getValue(Stats.BLOCK_MINED.get(ModBlocks.COSMIC_MOB_SPAWNER.get())) > 0)
            brokeSpawner(player);
        // Vanilla pickup statistics identify the collector. Shared run awards cannot establish that history.
        if (!hasFirstBloom(player)) {
            for (String bloom : WatsonOutcome.BLOOMS) {
                var item = BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(bloom));
                if (item != null && player.getStats().getValue(Stats.ITEM_PICKED_UP.get(item)) > 0) {
                    grant(player, ONE_OF_SIX);
                    break;
                }
            }
        }
        // The legacy group award required every recipient to have planted their own banner.
        if (!hasPlantedFlag(player) && (earned(player, CosmicAchievementIds.PLANT_FLAGS)
                || DungeonLifecycleService.findActiveRunForPlayer(player)
                    .filter(run -> PlantFlagData.get(player.level().getServer()).planted(run.runId()).contains(player.getUUID()))
                    .isPresent())) plantedFlag(player);
    }
}
