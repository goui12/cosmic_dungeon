package net.goui.cosmicdungeon.achievement.plantflags;

import net.goui.cosmicdungeon.console.ConsoleEvents;
import net.goui.cosmicdungeon.console.Feed;

import net.goui.cosmicdungeon.achievement.CosmicAchievementIds;
import net.goui.cosmicdungeon.achievement.CosmicAdvancementUtil;
import net.goui.cosmicdungeon.dungeon.DungeonLifecycleService;
import net.goui.cosmicdungeon.achievement.tutorial.TutorialAchievements;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData;
import net.goui.cosmicdungeon.playerclass.api.ClassItemUtil;
import net.goui.cosmicdungeon.playerclass.api.ClassNbtUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PlantFlagService {
    private PlantFlagService() {}
    private static final Pattern DUNGEON_NUMBER_PATTERN = Pattern.compile(".*?(\\d+)$");

    public static void recordFlagPlanted(ServerPlayer sp, BlockPos pos, PlantedBannerAttunement attunement) {
        if (sp == null || sp.level().isClientSide() || attunement == null) return;
        MinecraftServer server = sp.level().getServer();
        if (server == null) return;
        PlantFlagData data = PlantFlagData.get(server);

        var runOpt = DungeonLifecycleService.findActiveRunForPlayer(sp);
        if (runOpt.isEmpty()) return;
        DungeonRunRegistryData.RunRecord run = runOpt.get();
        if (WatsonFlagPads.forPlayer(sp, run).filter(p -> p.above().equals(pos)).isEmpty()) return;

        Integer runDungeon = dungeonNumberFromId(run.dungeonId());
        if (runDungeon == null || runDungeon != attunement.dungeon()) {
            sp.sendSystemMessage(Component.literal("This flag is attuned to D" + attunement.dungeon() + ", but this run is " + run.dungeonId() + ".").withStyle(ChatFormatting.RED));
            return;
        }

        String playerClass = ClassNbtUtil.getClassId(sp);
        if (!attunement.classId().equals(playerClass)) {
            sp.sendSystemMessage(Component.literal("This flag is attuned to " + ClassItemUtil.displayNameForClass(attunement.classId())
                    + ", but you are " + ClassItemUtil.displayNameForClass(playerClass) + ".").withStyle(ChatFormatting.RED));
            return;
        }

        data.markPlanted(run.runId(), sp.getUUID());
        TutorialAchievements.plantedFlag(sp);
        WatsonFlagPads.plantHiredFlags(sp, run, data);
        ConsoleEvents.notice(sp, Component.literal("Your " + ClassItemUtil.displayNameForClass(attunement.classId())
                + " flag has been planted.").withStyle(ChatFormatting.GREEN), false, Feed.FLAG, Feed.OBJECTIVE);
        completeIfReady(server, run.runId());
    }

    public static void initializeRun(MinecraftServer server, long runId) {
        if (server != null) PlantFlagData.get(server).initializeRun(runId);
    }

    public static void clearForRun(MinecraftServer server, long runId) {
        if (server == null) return;
        PlantFlagData data = PlantFlagData.get(server);
        if (runId > 0L) data.clearRun(runId); else data.clearAllRuns();
    }

    public static void clearPlayerForRun(MinecraftServer server, long runId, UUID playerId) {
        if (server == null || runId <= 0L || playerId == null) return;
        PlantFlagData.get(server).clearPlayerFromRun(runId, playerId);
    }

    public static List<ServerPlayer> getOnlineEligiblePlayers(MinecraftServer server, DungeonRunRegistryData.RunRecord run) {
        if (server == null || run == null) return List.of();
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : run.orderedPlayers()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null && !sp.isSpectator() && !net.goui.cosmicdungeon.auth.AccessPolicy.isDeveloper(sp)) out.add(sp);
        }
        return out;
    }

    public static boolean completeIfReady(MinecraftServer server, long runId) {
        if (server == null || runId <= 0L) return false;
        PlantFlagData data = PlantFlagData.get(server);
        if (data.completed(runId)) return false;
        DungeonRunRegistryData.RunRecord run = DungeonRunRegistryData.get(server).getRun(runId).orElse(null);
        if (run == null || run.stateEnum() != net.goui.cosmicdungeon.dungeon.DungeonRunState.ACTIVE) return false;
        if(run.dungeonId().equals("dungeon_1")&&!net.goui.cosmicdungeon.dungeon.d1.D1MembershipService.flagsCanComplete(server,runId))return false;
        List<ServerPlayer> online = getOnlineEligiblePlayers(server, run);
        if (online.isEmpty()) return false;
        Set<UUID> planted = data.planted(runId);
        if (!online.stream().map(ServerPlayer::getUUID).allMatch(planted::contains)) return false;
        for (var hire : run.mercenaries()) {
            if (planted.contains(hire.id())) continue;
            var hirer = online.stream().filter(player -> player.getUUID().equals(hire.hirer())).findFirst();
            if (hirer.isEmpty()) continue;
            WatsonFlagPads.plantHiredFlags(hirer.get(), run, data);
            if (!data.planted(runId).contains(hire.id())) return false;
        }
        for (ServerPlayer sp : online) CosmicAdvancementUtil.grant(sp, CosmicAchievementIds.PLANT_FLAGS);
        for(var member:online)ConsoleEvents.notice(member, Component.literal("The planted banners stir. Gather near Watson.")
                .withStyle(ChatFormatting.GOLD), false, Feed.OBJECTIVE, Feed.FLAG, Feed.CHECKPOINT);
        data.setCompleted(runId, true);
        return true;
    }

    public static boolean completeIfReady(MinecraftServer server) {
        boolean any = false;
        if (server == null) return false;
        for (var run : DungeonRunRegistryData.get(server).listAllRuns()) {
            if (run.stateEnum() != net.goui.cosmicdungeon.dungeon.DungeonRunState.ACTIVE) continue;
            net.goui.cosmicdungeon.mercenary.MercenaryRespawns.reviveAtPads(server, run);
            any |= completeIfReady(server, run.runId());
        }
        return any;
    }

    private static Integer dungeonNumberFromId(String dungeonId) {
        if (dungeonId == null) return null;
        Matcher m = DUNGEON_NUMBER_PATTERN.matcher(dungeonId);
        if (!m.matches()) return null;
        try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException ex) { return null; }
    }
}
