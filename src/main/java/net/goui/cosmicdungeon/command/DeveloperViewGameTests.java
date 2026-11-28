package net.goui.cosmicdungeon.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.UUID;
import net.goui.cosmicdungeon.auth.Rank;
import net.goui.cosmicdungeon.auth.RankStore;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.util.FakePlayer;

public final class DeveloperViewGameTests {
    private DeveloperViewGameTests() {}

    public static void xrayAccess(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "MazeAuthor"));
        var ranks = RankStore.get(level);
        var dispatcher = level.getServer().getCommands().getDispatcher();
        var source = player.createCommandSourceStack();
        try {
            var command = dispatcher.getRoot().getChild("xray");
            helper.assertTrue(command != null && !command.canUse(source), Component.literal("X-ray hidden for dungeoneers"));
            ranks.setRank(player.getUUID(), Rank.DEVELOPER);
            helper.assertTrue(command.canUse(source), Component.literal("X-ray available to developers"));
            for (int bad : new int[]{-1, 17}) {
                try {
                    dispatcher.execute("xray " + bad, source);
                    helper.fail(Component.literal("X-ray accepted out-of-range radius " + bad));
                } catch (CommandSyntaxException expected) {
                    // Brigadier rejects the argument before the action can execute.
                }
            }
            helper.assertTrue(dispatcher.execute("xray 16", source) == 1 && dispatcher.execute("xray 0", source) == 1,
                    Component.literal("Developer can enable and disable the maximum cutaway"));
            var parsed = dispatcher.parse("xray 5", source);
            ranks.setRank(player.getUUID(), Rank.DUNGEONEER);
            helper.assertTrue(dispatcher.execute(parsed) == 0, Component.literal("Rank revocation beats a pre-parsed command"));
        } catch (CommandSyntaxException unexpected) {
            throw new IllegalStateException("Could not run developer X-ray command", unexpected);
        } finally {
            ranks.clearRank(player.getUUID());
        }
        helper.succeed();
    }
}
