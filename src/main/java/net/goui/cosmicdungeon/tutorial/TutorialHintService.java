package net.goui.cosmicdungeon.tutorial;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads;
import net.goui.cosmicdungeon.achievement.tutorial.TutorialAchievements;
import net.goui.cosmicdungeon.dungeon.DungeonRunProgressData;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData;
import net.goui.cosmicdungeon.dungeon.DungeonRunState;
import net.goui.cosmicdungeon.dungeon.d1.D1Members;
import net.goui.cosmicdungeon.dungeon.d1.D1RunData;
import net.goui.cosmicdungeon.network.ModNetwork;
import net.goui.cosmicdungeon.network.TutorialHintsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class TutorialHintService {
    private static Map<UUID, TutorialHintsPayload> sent = new HashMap<>();

    private TutorialHintService() {}

    @SubscribeEvent
    public static void sync(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server.getTickCount() % 10 != 0) return;
        if (server.getPlayerList().getPlayers().isEmpty()) {
            sent.clear();
            return;
        }
        var current = new HashMap<UUID, TutorialHintsPayload>();
        for (var run : DungeonRunRegistryData.get(server).listAllRuns()) {
            if (run.stateEnum() != DungeonRunState.ACTIVE || !run.dungeonId().equals("dungeon_1")
                    || run.instanceSlot() < 1 || D1RunData.get(server).sealed(run.runId())) continue;
            var members = D1Members.active(server, run);
            int count = -1;
            for (var member : members) {
                if (!run.containsDimension(member.level().dimension())) continue;
                boolean firstBloom = TutorialAchievements.hasFirstBloom(member);
                Optional<BlockPos> pad = TutorialAchievements.hasPlantedFlag(member)
                        ? Optional.empty() : WatsonFlagPads.forPlayer(member);
                if (firstBloom && pad.isEmpty()) continue;
                if (!firstBloom && count < 0) count = heldBlooms(server, run, members);
                var view = new TutorialHintsPayload(run.runId(), member.level().dimension().location(),
                        firstBloom ? -1 : count, pad);
                current.put(member.getUUID(), view);
                if (!view.equals(sent.get(member.getUUID()))) ModNetwork.sendTo(member, view);
            }
        }
        for (UUID previous : sent.keySet()) {
            if (current.containsKey(previous)) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(previous);
            if (player != null) ModNetwork.sendTo(player, TutorialHintsPayload.EMPTY);
        }
        sent = current;
    }

    private static int heldBlooms(MinecraftServer server, DungeonRunRegistryData.RunRecord run, List<ServerPlayer> members) {
        // BloomSharedAdvancements already samples the physical inventory of each player in the run.
        var progress = DungeonRunProgressData.get(server);
        long held = 0;
        for (var member : members) {
            if (run.containsDimension(member.level().dimension())) {
                held |= progress.getBloomMask(run.runId(), member.getUUID());
            }
        }
        return Long.bitCount(held & 0x3fL);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sent.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        sent.clear();
    }
}
