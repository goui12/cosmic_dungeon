package net.goui.cosmicdungeon.dungeon.d1;

import net.goui.cosmicdungeon.Config;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.dungeon.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;

/** Q&A D23/D56: all six real Bloom items, one hand-in, one outcome for this instance. */
@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class D1WatsonService {
    private static final String RUN_TAG = "cosmicdungeon_d1_watson_run";
    private static final String ENTITY_KEY = "watson_entity";
    private static final String RETIRED = "retired";
    private D1WatsonService() {}

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server.overworld().getGameTime() % Config.WATSON_POLL_TICKS.get() != 0) return;
        for (var run : DungeonRunRegistryData.get(server).listAllRuns()) {
            if (!eligible(run)) continue;
            maintain(server, run, false);
        }
    }

    private static boolean eligible(DungeonRunRegistryData.RunRecord run) {
        return run != null && run.dungeonId().equals("dungeon_1")
                && run.stateEnum() == DungeonRunState.ACTIVE && run.instanceSlot() > 0;
    }

    public static void initialize(MinecraftServer server, DungeonRunRegistryData.RunRecord run) {
        if (eligible(run)) maintain(server, run, true);
    }

    private static void maintain(MinecraftServer server, DungeonRunRegistryData.RunRecord run, boolean starting) {
        var data = D1RunData.get(server);
        Entity current = existing(server, data, run.runId());
        if (data.sealed(run.runId())) {
            retire(data, run.runId(), current);
            return;
        }
        var site = WatsonMarkerData.initialize(server, run).orElse(null);
        if (site == null) return;
        var level = site.level();
        var pos = site.pos();
        var index = WatsonMarkerData.get(level);
        if (index.preparedRun != run.runId()) {
            level.getChunk(pos);
            if (level.getBlockState(pos).is(net.goui.cosmicdungeon.block.ModBlocks.JOHN_WATSON.get()))
                level.removeBlock(pos, false);
            net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads.initialize(site, run);
            index.preparedRun = run.runId();
            starting = true;
        } else {
            net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads.reconcile(site, run, false);
        }
        if (current != null && !site.matches(current.level(), current.blockPosition())) {
            retire(data, run.runId(), current);
            current = null;
        }
        if (current != null || !level.hasChunkAt(pos)) return;

        var previous = data.values(run.runId(), ENTITY_KEY);
        // A persisted villager UUID may still be joining from disk. Never race its chunk entity load.
        if ((!starting || !previous.isEmpty()) && !level.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(pos).toLong())) return;
        Villager watson = EntityType.VILLAGER.create(level, EntitySpawnReason.TRIGGERED);
        if (watson == null) return;
        watson.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        watson.setCustomName(Component.literal("John Hamish Watson"));
        watson.setCustomNameVisible(true);
        watson.setNoAi(true);
        watson.setInvulnerable(true);
        watson.setSilent(true);
        watson.setPersistenceRequired();
        watson.getPersistentData().putLong(RUN_TAG, run.runId());
        data.setValue(run.runId(), ENTITY_KEY, watson.getUUID().toString());
        boolean added = false;
        try {
            added = level.addFreshEntity(watson);
        } finally {
            if (!added) {
                data.setValue(run.runId(), ENTITY_KEY, previous.isEmpty() ? "" : previous.getFirst());
                watson.discard();
            }
        }
    }

    @SubscribeEvent public static void joined(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel level))return;
        var entity=event.getEntity();long runId=entity.getPersistentData().getLongOr(RUN_TAG,0);
        if(runId<=0)return;
        var run=DungeonRunRegistryData.get(level.getServer()).getRun(runId).orElse(null);
        var data=D1RunData.get(level.getServer());var ids=data.values(runId,ENTITY_KEY);
        var site = eligible(run) ? WatsonMarkerData.initialize(level.getServer(), run).orElse(null) : null;
        if(run==null||!run.dungeonId().equals("dungeon_1")||run.stateEnum()!=DungeonRunState.ACTIVE
                ||data.sealed(runId)||!run.containsDimension(level.dimension())
                ||site == null || !site.matches(level, entity.blockPosition())
                ||(!ids.isEmpty()&&!ids.getFirst().equals(entity.getUUID().toString()))){
            event.setCanceled(true);entity.discard();return;
        }
        data.setValue(runId,ENTITY_KEY,entity.getUUID().toString());
    }

    private static Entity existing(MinecraftServer server, D1RunData data, long runId) {
        var ids = data.values(runId, ENTITY_KEY);
        if (ids.isEmpty() || ids.getFirst().equals(RETIRED)) return null;
        try {
            UUID id = UUID.fromString(ids.getFirst());
            for (var level : server.getAllLevels()) {
                Entity entity = level.getEntity(id);
                if (entity != null && entity.isAlive()
                        && entity.getPersistentData().getLongOr(RUN_TAG, 0L) == runId) return entity;
            }
        } catch (IllegalArgumentException invalid) { return null; }
        return null;
    }
    private static void retire(D1RunData data, long runId, Entity existing) {
        if (!data.values(runId, ENTITY_KEY).equals(List.of(RETIRED))) data.setValue(runId, ENTITY_KEY, RETIRED);
        if (existing != null) existing.discard();
    }
    private static List<ServerPlayer> gathered(MinecraftServer server, DungeonRunRegistryData.RunRecord run,
                                               ServerLevel level, BlockPos pos) {
        List<ServerPlayer> members = new ArrayList<>();
        double radiusSquared = Config.WATSON_RADIUS.get() * Config.WATSON_RADIUS.get();
        for (UUID id : run.orderedPlayers()) {
            var member = server.getPlayerList().getPlayer(id);
            // A disconnected member still belongs to the run until lifecycle removal. They block completion.
            if (member == null) return List.of();
            if (AccessPolicy.isDeveloper(member)) continue;
            if (!member.isAlive() || member.isSpectator() || member.level() != level
                    || member.distanceToSqr(Vec3.atBottomCenterOf(pos)) > radiusSquared) return List.of();
            members.add(member);
        }
        return List.copyOf(members);
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND) return;
        Entity watson = event.getTarget();
        long runId = watson.getPersistentData().getLongOr(RUN_TAG, 0L);
        if (runId <= 0) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (AccessPolicy.isDeveloper(player)) return;
        var server = player.level().getServer();
        var run = DungeonRunRegistryData.get(server).getRun(runId).orElse(null);
        var data = D1RunData.get(server);
        var site = WatsonMarkerData.runSite(server, run).orElse(null);
        if (run == null || run.stateEnum() != DungeonRunState.ACTIVE || !run.containsPlayer(player.getUUID())
                || !run.containsDimension(player.level().dimension()) || site == null
                || !site.matches(player.level(), watson.blockPosition())
                || existing(server, data, runId) != watson || player.distanceToSqr(watson) > 64.0) return;
        if (!net.goui.cosmicdungeon.achievement.plantflags.PlantFlagData.get(server).completed(runId)) {
            player.sendSystemMessage(Component.literal("Plant your party’s class flags before handing in the Blooms."));
            return;
        }
        var members = gathered(server, run, player.level(), site.pos());
        if (!members.contains(player)) {
            player.sendSystemMessage(Component.literal("Every dungeoneer in this instance must gather near Watson."));
            return;
        }
        if (data.sealed(runId)) return;
        members.forEach(ServerPlayer::closeContainer);
        if (!net.goui.cosmicdungeon.transaction.InventoryTransactionGuard.readyForCleanup(server, run.orderedPlayers())
                || DungeonRunRegistryData.get(server).starting(runId)) {
            player.sendSystemMessage(Component.literal("Finish pending item recovery before handing in the Blooms."));
            return;
        }
        members = gathered(server, run, player.level(), site.pos());
        if (!members.contains(player)) return;
        if (D1WatsonRecovery.begin(server, run, members)) watson.discard();
    }

    // TODO(M89-M92/D52-D55, D2+): Story Template 1VwuK2NIRUTIxIMOFviWlVPZ_gz09yRjmYdSNlxxQkyY
    // (2026-07-06) and Watson 1e1po-TpjWQpTJ6ueIfnpTDNRZ1za3J7434Y4nFXvSmo (2026-07-10):
    // after restoring Watson, Atlach-Nacha's thread remains. Later quests require Shattered
    // Realities from Shudde M'ell, Dagon/Hydra, Atlach-Nacha, and Nyarlathotep. Do not unlock
    // D2 party ready flow, Anchors, the final trap or ending rewards during this D1 pass.
}
