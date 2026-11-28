package net.goui.cosmicdungeon.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.goui.cosmicdungeon.auth.Rank;
import net.goui.cosmicdungeon.auth.RankStore;
import net.goui.cosmicdungeon.rift.RiftRegistryData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class RiftDestinationGameTests {
    private RiftDestinationGameTests() {}

    public static void teleport(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var channel = new EmbeddedChannel();
        var player = createPlayer(level, channel);
        var ranks = RankStore.get(level);
        var rifts = RiftRegistryData.get(level);
        var dispatcher = level.getServer().getCommands().getDispatcher();
        var aliases = List.of("rd tp ", "rift destination tp ");
        var target = helper.absolutePos(new BlockPos(0, 2, 0));
        var start = target.offset(4, 0, 0);
        String name = "Test rift " + player.getUUID();
        var floor = level.getBlockState(target.below());
        var feet = level.getBlockState(target);
        var head = level.getBlockState(target.above());
        try {
            level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(target.above(), Blocks.AIR.defaultBlockState());
            check(helper, rifts.createDestination(name, level.dimension().location(), target), "Fixture destination already exists");
            for (String alias : aliases) {
                player.setPos(Vec3.atBottomCenterOf(start));
                ranks.setRank(player.getUUID(), Rank.DUNGEONEER);
                var source = player.createCommandSourceStack();
                check(helper, execute(dispatcher, source, alias + name) == 0
                        && player.blockPosition().equals(start), "Dungeoneer teleported with " + alias);
                ranks.setRank(player.getUUID(), Rank.DEVELOPER);
                check(helper, execute(dispatcher, source, alias + name + " missing") == 0
                        && player.blockPosition().equals(start), "Unknown destination moved the player");
                check(helper, execute(dispatcher, source, alias + name) == 1
                        && player.blockPosition().equals(target), "Developer could not reach named destination with " + alias);
                player.setPos(Vec3.atBottomCenterOf(start));
                check(helper, execute(dispatcher, source, alias + name.toUpperCase(java.util.Locale.ROOT)) == 1
                        && player.blockPosition().equals(target), "Mixed-case input must resolve the stored destination");
                String duplicate = name.toLowerCase(java.util.Locale.ROOT);
                check(helper, rifts.createDestination(duplicate, level.dimension().location(), target), "Case collision fixture failed");
                player.setPos(Vec3.atBottomCenterOf(start));
                try {
                    check(helper, execute(dispatcher, source, alias + name.toUpperCase(java.util.Locale.ROOT)) == 0
                            && player.blockPosition().equals(start), "Ambiguous input must not teleport");
                    check(helper, execute(dispatcher, source, alias + duplicate) == 1
                            && player.blockPosition().equals(target), "Exact spelling must select its original destination");
                } finally {
                    rifts.deleteDestination(duplicate);
                }
                // A parsed command can outlive its original permission check.
                var parsed = dispatcher.parse(alias + name, source);
                ranks.setRank(player.getUUID(), Rank.DUNGEONEER);
                player.setPos(Vec3.atBottomCenterOf(start));
                check(helper, dispatcher.execute(parsed) == 0 && player.blockPosition().equals(start),
                        "Revoking Developer after parse did not stop the teleport");
            }
        } catch (CommandSyntaxException unexpected) {
            throw new IllegalStateException("Could not execute parsed destination command", unexpected);
        } finally {
            rifts.deleteDestination(name);
            ranks.clearRank(player.getUUID());
            level.setBlockAndUpdate(target.below(), floor);
            level.setBlockAndUpdate(target, feet);
            level.setBlockAndUpdate(target.above(), head);
            player.discard();
            channel.finishAndReleaseAll();
        }
        helper.succeed();
    }

    private static int execute(CommandDispatcher<CommandSourceStack> dispatcher, CommandSourceStack source, String input) {
        try {
            return dispatcher.execute(input, source);
        } catch (CommandSyntaxException inaccessible) {
            return 0;
        }
    }

    private static ServerPlayer createPlayer(ServerLevel level, EmbeddedChannel channel) {
        var server = level.getServer();
        var profile = new GameProfile(UUID.randomUUID(), "RiftTester");
        var player = new ServerPlayer(server, level, profile, ClientInformation.createDefault());
        var connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override public Channel channel() { return channel; }
            @Override public boolean isConnected() { return true; }
        };
        player.connection = new ServerGamePacketListenerImpl(server, connection, player,
                CommonListenerCookie.createInitial(profile, false)) {
            @Override public void send(Packet<?> packet) {}
            @Override public void send(Packet<?> packet, ChannelFutureListener listener) {}
        };
        return player;
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, Component.literal(message));
    }
}
