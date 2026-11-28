package net.goui.cosmicdungeon.achievement.tutorial;

import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.goui.cosmicdungeon.block.ModBlocks;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.advancements.AdvancementVisibilityEvaluator;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** Native event and advancement fixtures use distinct player identities for each run. */
public final class TutorialGameTests {
    private TutorialGameTests() {}

    private static final class PlayerFixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final ServerPlayer player;

        PlayerFixture(ServerLevel level, String name) {
            var profile = new GameProfile(UUID.randomUUID(), name);
            player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
            var connection = new Connection(PacketFlow.SERVERBOUND) {
                @Override public Channel channel() { return channel; }
                @Override public boolean isConnected() { return true; }
            };
            player.connection = new ServerGamePacketListenerImpl(level.getServer(), connection, player, CommonListenerCookie.createInitial(profile, false)) {
                @Override public void send(Packet<?> packet) {}
                @Override public void send(Packet<?> packet, ChannelFutureListener listener) {}
            };
        }

        @Override public void close() {
            player.discard();
            channel.finishAndReleaseAll();
        }
    }

    private static boolean earned(ServerPlayer player, ResourceLocation id) {
        var holder = player.level().getServer().getAdvancements().get(id);
        if (holder == null) throw new IllegalStateException("Missing tutorial advancement " + id);
        return player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static void collect(ServerLevel level, ServerPlayer player, ItemStack item) {
        var drop = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), item);
        drop.setNoPickUpDelay();
        drop.playerTouch(player);
    }

    public static void personalMilestones(GameTestHelper helper) {
        var level = helper.getLevel();
        try (var collector = new PlayerFixture(level, "BloomCollector"); var teammate = new PlayerFixture(level, "BloomTeammate")) {
            var player = collector.player;
            var root = level.getServer().getAdvancements().tree().get(TutorialAchievements.ROOT);
            var visible = new HashSet<ResourceLocation>();
            AdvancementVisibilityEvaluator.evaluateVisibility(root, node -> node == root,
                    (node, shown) -> { if (shown) visible.add(node.holder().id()); });
            for (var row : TutorialAchievements.PATH) for (var id : row)
                helper.assertTrue(visible.contains(id) && !earned(player, id),
                        Component.literal("Objective is visible before earning it: " + id));
            collect(level, player, new ItemStack(ModBlocks.LESSER_BLOOM.get()));
            helper.assertTrue(!earned(player, TutorialAchievements.ONE_OF_MANY), Component.literal("Lesser Bloom before first spectral pickup is locked"));
            var flower = new ItemStack(ModBlocks.BLOOM_OF_QUIET_ASSURANCE.get());
            collect(level, player, flower);
            helper.assertTrue(TutorialAchievements.hasFirstBloom(player) && !TutorialAchievements.hasFirstBloom(teammate.player),
                    Component.literal("Only the actual picker earns the lifetime spectral milestone"));
            helper.assertTrue(!earned(player, TutorialAchievements.ONE_OF_MANY), Component.literal("Existing Lesser Bloom is not a new pickup"));
            collect(level, player, new ItemStack(ModBlocks.LESSER_BLOOM.get()));
            helper.assertTrue(earned(player, TutorialAchievements.ONE_OF_MANY), Component.literal("Later personal Lesser Bloom pickup earns One of Many"));
            var spawner = ModBlocks.COSMIC_MOB_SPAWNER.get();
            spawner.playerDestroy(level, player, helper.absolutePos(BlockPos.ZERO), spawner.defaultBlockState(), null, new ItemStack(Items.IRON_PICKAXE));
            var retired = TutorialAchievements.RETIRED_SPAWNER;
            helper.assertTrue(!visible.contains(retired) && !earned(player, retired)
                            && level.getServer().getAdvancements().get(retired).value().display().isEmpty(),
                    Component.literal("Retired spawner milestone stays hidden and cannot be gained by breaking a spawner"));
            TutorialAchievements.plantedFlag(player);
            helper.assertTrue(TutorialAchievements.hasPlantedFlag(player) && !TutorialAchievements.hasPlantedFlag(teammate.player),
                    Component.literal("The flag milestone belongs to the planter"));
            TutorialAchievements.outcome(player, false);
            helper.assertTrue(TutorialAchievements.hasOutcome(player, false) && !TutorialAchievements.hasOutcome(player, true),
                    Component.literal("One Watson outcome leaves its alternative available"));
            helper.succeed();
        }
    }

    @SuppressWarnings("unchecked")
    public static void villagerScope(GameTestHelper helper) {
        var level = helper.getLevel();
        var registry = DungeonRunRegistryData.get(level.getServer());
        Map<Long, DungeonRunRegistryData.RunRecord> runs;
        try {
            var field = DungeonRunRegistryData.class.getDeclaredField("runsById");
            field.setAccessible(true);
            runs = (Map<Long, DungeonRunRegistryData.RunRecord>) field.get(registry);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
        long id = Long.MAX_VALUE - 13821;
        if (runs.containsKey(id)) throw new IllegalStateException("Tutorial fixture run ID is in use");
        try (var fixture = new PlayerFixture(level, "DungeonShopper")) {
            var player = fixture.player;
            var villager = EntityType.VILLAGER.create(level, EntitySpawnReason.TRIGGERED);
            var zombie = EntityType.ZOMBIE.create(level, EntitySpawnReason.TRIGGERED);
            helper.assertTrue(villager != null && zombie != null, Component.literal("Native merchant fixtures"));
            var offer = new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.BREAD), 2, 0, 0.0f);
            villager.setTradingPlayer(player);
            villager.notifyTrade(offer);
            helper.assertTrue(!earned(player, TutorialAchievements.MERCHANT), Component.literal("A completed lobby trade is excluded"));
            var dimension = level.dimension().location().toString();
            runs.put(id, new DungeonRunRegistryData.RunRecord(id, "dungeon_1", dimension, 0, List.of("cosmicdungeon:elsewhere"),
                    1, "ACTIVE", "", 0, List.of(player.getUUID()), List.of(), List.of()));
            helper.assertTrue(!TutorialAchievements.dungeonVillager(player, villager), Component.literal("Run membership alone is insufficient"));
            runs.put(id, new DungeonRunRegistryData.RunRecord(id, "dungeon_1", dimension, 0, List.of(dimension),
                    1, "ACTIVE", "", 0, List.of(player.getUUID()), List.of(), List.of()));
            helper.assertTrue(TutorialAchievements.dungeonVillager(player, villager) && !TutorialAchievements.dungeonVillager(player, zombie),
                    Component.literal("Only a villager inside the player's active instance qualifies"));
            helper.assertTrue(!earned(player, TutorialAchievements.MERCHANT), Component.literal("Checking a vendor does not commit a trade"));
            villager.notifyTrade(offer);
            helper.assertTrue(earned(player, TutorialAchievements.MERCHANT), Component.literal("A completed in-instance trade earns Merchant Endeavors"));
            helper.succeed();
        } finally {
            runs.remove(id);
        }
    }
}
