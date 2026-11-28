package net.goui.cosmicdungeon.playerclass.d1;

import com.mojang.serialization.Codec;
import java.util.UUID;
import net.goui.cosmicdungeon.achievement.tutorial.TutorialAchievements;
import net.goui.cosmicdungeon.dungeon.d1.D1WatsonRecovery;
import net.goui.cosmicdungeon.dungeon.d1.WatsonReceipt;
import net.goui.cosmicdungeon.economy.PlayerCurrencyData;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** Exercise login reconciliation with an actual player and the server's tutorial advancement data. */
public final class WatsonTutorialGameTests {
    private WatsonTutorialGameTests() {}

    @SuppressWarnings("unchecked")
    private static Codec<PlayerCurrencyData> codec() {
        try {
            var field = PlayerCurrencyData.class.getDeclaredField("CODEC");
            field.setAccessible(true);
            return (Codec<PlayerCurrencyData>) field.get(null);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    public static void rewardRecovery(GameTestHelper helper) {
        try (var f = new CosmicSpawnerGameTests.Fixture(helper, Long.MAX_VALUE - 912)) {
            var server = f.level.getServer();
            var storage = server.overworld().getDataStorage();
            var original = PlayerCurrencyData.get(server);
            boolean dirty = original.isDirty();
            try {
                var codec = codec();
                storage.set(PlayerCurrencyData.TYPE, codec.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow());
                var account = PlayerCurrencyData.get(server);
                var owner = f.player.getUUID();
                account.setCapacityTrace(owner, 2000);

                f.check(D1WatsonRecovery.login(f.player) && account.getBalanceTrace(owner) == 0
                                && !TutorialAchievements.hasOutcome(f.player, true)
                                && !TutorialAchievements.hasOutcome(f.player, false),
                        "Without a committed Watson outcome login grants no Trace or ending achievement");
                var failure = new WatsonReceipt(owner, 10, UUID.randomUUID(), false);
                account.earnWatsonOutcome(failure);
                var saved = codec.encodeStart(NbtOps.INSTANCE, account).getOrThrow();
                storage.set(PlayerCurrencyData.TYPE, codec.parse(NbtOps.INSTANCE, saved).getOrThrow());
                account = PlayerCurrencyData.get(server);
                f.check(D1WatsonRecovery.login(f.player) && account.getBalanceTrace(owner) == 10
                                && TutorialAchievements.hasOutcome(f.player, false)
                                && !TutorialAchievements.hasOutcome(f.player, true),
                        "Saved account restores exactly the earned ending after a separate advancement save cut");
                account.earnWatsonOutcome(failure);
                account.earnWatsonOutcome(new WatsonReceipt(owner, 11, UUID.randomUUID(), true));
                account.earnWatsonOutcome(new WatsonReceipt(owner, 12, UUID.randomUUID(), true));
                account.clearRunReceipts(10);
                f.check(D1WatsonRecovery.login(f.player) && TutorialAchievements.hasOutcome(f.player, true)
                                && TutorialAchievements.hasOutcome(f.player, false)
                                && account.getBalanceTrace(owner) == 1010,
                        "Either ending independently pays once across later hand-ins and cleanup");
            } finally {
                storage.set(PlayerCurrencyData.TYPE, original);
                original.setDirty(dirty);
            }
        }
        helper.succeed();
    }
}
