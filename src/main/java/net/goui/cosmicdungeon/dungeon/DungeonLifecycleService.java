package net.goui.cosmicdungeon.dungeon;

import net.goui.cosmicdungeon.console.ConsoleEvents;
import net.goui.cosmicdungeon.console.Feed;

import net.goui.cosmicdungeon.achievement.plantflags.PlantFlagService;
import net.goui.cosmicdungeon.advancement.BloomSharedAdvancements;
import net.goui.cosmicdungeon.block.custom.ClassSelectorTeleportUtil;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.door.DoorPassageTracker;
import net.goui.cosmicdungeon.entity.MetalmancerGolemEntity;
import net.goui.cosmicdungeon.playerclass.api.ClassData;
import net.goui.cosmicdungeon.playerclass.api.ClassKeys;
import net.goui.cosmicdungeon.playerclass.api.ClassNet;
import net.goui.cosmicdungeon.playerclass.metalmancer.MetalmancerResonanceTracker;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.AABB;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class DungeonLifecycleService {
    private DungeonLifecycleService() {}

    private static final String KEY_METALMANCER_ROOT = "metalmancer";
    private static final String KEY_PENDING_SELECTOR = "pending_class_selector";
    private static final String KEY_RUN_TEMP = "run_temp";
    private record PendingReset(
            String dungeonId,
            long runId,
            DungeonResetReason reason,
            int instanceSlot,
            String snapshotIdOrNull,
            long nextAttemptTick,
            int attemptsRemaining
    ) {}

    private static final Map<String, PendingReset> PENDING_RESETS = new HashMap<>();
    private static final long RESET_RETRY_DELAY_TICKS = 100L; // 5 seconds
    private static final int RESET_MAX_ATTEMPTS = 12;         // 60 seconds total retry window
    public sealed interface InstancePreparation permits PreparedInstance, PreparationError {}
    public record PreparationError(String message) implements InstancePreparation {}
    public record PreparedInstance(DungeonDefinition definition, int slot, long runId,
                                   Map<net.minecraft.resources.ResourceKey<Level>, net.minecraft.resources.ResourceKey<Level>> dimensions)
            implements InstancePreparation {
        public ServerLevel resolve(MinecraftServer server, net.minecraft.resources.ResourceKey<Level> template) {
            var physical = dimensions.get(template);
            return physical == null ? null : server.getLevel(physical);
        }
    }
    public static Optional<DungeonRunRegistryData.RunRecord> findActiveRunForPlayer(ServerPlayer sp) {
        if (sp == null || !(sp.level() instanceof ServerLevel sl)) return Optional.empty();

        DungeonRunRegistryData runs = DungeonRunRegistryData.get(sl.getServer());
        Optional<DungeonRunRegistryData.RunRecord> opt = runs.findRunForPlayer(sp.getUUID());
        if (opt.isEmpty()) return Optional.empty();

        DungeonRunRegistryData.RunRecord run = opt.get();
        return run.stateEnum() == DungeonRunState.ACTIVE ? Optional.of(run) : Optional.empty();
    }


    public static boolean isGroupLeader(ServerPlayer sp) {
        if (sp == null) return false;
        Optional<DungeonRunRegistryData.RunRecord> run = findActiveRunForPlayer(sp);
        return run.flatMap(DungeonRunRegistryData.RunRecord::groupLeader)
                .map(sp.getUUID()::equals)
                .orElse(false);
    }

    public static String kickRunMember(ServerPlayer leader, ServerPlayer target) {
        if (leader == null || target == null) return "Leader or target was null.";
        if (leader.getUUID().equals(target.getUUID())) return "The Group Leader cannot kick themselves.";

        MinecraftServer server = leader.level().getServer();
        if (server == null) return "Server was null.";

        DungeonRunRegistryData runs = DungeonRunRegistryData.get(server);
        Optional<DungeonRunRegistryData.RunRecord> leaderRunOpt = runs.findRunForPlayer(leader.getUUID());
        if (leaderRunOpt.isEmpty() || leaderRunOpt.get().stateEnum() != DungeonRunState.ACTIVE) {
            return "You are not the Group Leader of an active dungeon run.";
        }

        DungeonRunRegistryData.RunRecord run = leaderRunOpt.get();
        if (!run.groupLeader().map(leader.getUUID()::equals).orElse(false)) {
            return "Only the Group Leader can kick dungeon members.";
        }
        if (!run.containsPlayer(target.getUUID())) {
            return target.getName().getString() + " is not in your dungeon run.";
        }

        DungeonDefinition def = DungeonDefinitions.byId(run.dungeonId()).orElse(null);
        DungeonPlayerRunSnapshot snapshot = run.snapshotFor(target.getUUID())
                .orElseGet(() -> snapshotPlayer(target));

        if(!net.goui.cosmicdungeon.transaction.InventoryTransactionGuard.readyForCleanup(server,List.of(target.getUUID())))
            return "This member has pending inventory recovery; finish it before removing them.";
        if (run.dungeonId().equals("dungeon_1")) {
            if (runs.starting(run.runId())) return "Dungeon entry is still recovering.";
            if (!DungeonInventoryHandoffs.cleanup(server, run, target.getUUID(), "KICKED"))
                return "This member's saved inventory handoff needs recovery.";
        } else {
            snapshot = cleanupSnapshot(server, run, target, snapshot);
            applyRecoveryToLivePlayer(server, target, def, snapshot, true, "KICKED", run.runId());
            PendingDungeonRecoveryData.get(server).remove(target.getUUID());
            runs.removePlayer(run.runId(), target.getUUID());
            DungeonRunProgressData.get(server).clearPlayerFromRun(run.runId(), target.getUUID());
            PlantFlagService.clearPlayerForRun(server, run.runId(), target.getUUID());
        }

        target.sendSystemMessage(Component.literal("You were kicked from the dungeon by the Group Leader.").withStyle(ChatFormatting.RED));
        leader.sendSystemMessage(Component.literal("Kicked " + target.getName().getString() + " from the dungeon.").withStyle(ChatFormatting.YELLOW));

        DungeonRunRegistryData.RunRecord updated = runs.getRun(run.runId()).orElse(null);
        if (updated != null && updated.orderedPlayers().isEmpty()) {
            finishRun(server, updated.runId(), DungeonResetReason.ABANDONED, null);
        } else if (updated != null && allOnlineTrackedPlayersCompletionExited(server, updated)) {
            finishRun(server, updated.runId(), DungeonResetReason.COMPLETED, null);
        }

        return null;
    }

    public static void removeLinkDeadD1Member(MinecraftServer server,long runId,UUID playerId){
        var runs=DungeonRunRegistryData.get(server);var run=runs.getRun(runId).orElse(null);
        if(run==null||!run.dungeonId().equals("dungeon_1")||run.stateEnum()!=DungeonRunState.ACTIVE
                ||!run.containsPlayer(playerId)||server.getPlayerList().getPlayer(playerId)!=null)return;
        if(!net.goui.cosmicdungeon.transaction.InventoryTransactionGuard.readyForCleanup(server,List.of(playerId)))return;
        if (runs.starting(runId) || !DungeonInventoryHandoffs.cleanup(server, run, playerId, "LINK_DEAD")) return;
        var updated=runs.getRun(runId).orElse(null);
        if(updated!=null&&updated.orderedPlayers().isEmpty())finishRun(server,runId,DungeonResetReason.ABANDONED,null);
    }

    public static String getStartRunBlocker(MinecraftServer server,
                                            net.minecraft.resources.ResourceKey<Level> dungeonDimension,
                                            Collection<UUID> party) {
        return getStartRunBlocker(server, dungeonDimension, party, true);
    }

    private static String getStartRunBlocker(MinecraftServer server,
                                             net.minecraft.resources.ResourceKey<Level> dungeonDimension,
                                             Collection<UUID> party, boolean requireFreeSlot) {
        if (server == null || dungeonDimension == null) return "Server or dungeon dimension was null.";

        DungeonDefinition def = DungeonDefinitions.byDimension(dungeonDimension).orElse(null);
        if (def == null) {
            return "No logical dungeon definition is registered for " + dungeonDimension.location();
        }

        DungeonRunRegistryData runs = DungeonRunRegistryData.get(server);
        if (requireFreeSlot && runs.firstAvailableSlot().isEmpty()) return "All " + DungeonInstanceSlots.SLOT_COUNT + " dungeon instance slots are occupied.";

        if (party != null) {
            for (UUID id : party) {
                if (id == null) continue;
                var pending = PendingDungeonRecoveryData.get(server);
                if (pending.handoff(id) != null || pending.get(id).isPresent()) return "A selected player has pending inventory recovery.";
                var player = server.getPlayerList().getPlayer(id);
                if (player != null && !net.goui.cosmicdungeon.transaction.InventoryTransactionGuard.beforeInventoryChange(player))
                    return "A selected player has pending item or payment recovery.";
                Optional<DungeonRunRegistryData.RunRecord> other = runs.findRunForPlayer(id);
                if (other.isPresent()) {
                    return "A selected player is already tracked in run " + other.get().runId() + ".";
                }
            }
        }

        return null;
    }

    public static InstancePreparation prepareRunInstance(MinecraftServer server,
                                                         net.minecraft.resources.ResourceKey<Level> dungeonDimension,
                                                         Collection<UUID> party) {
        return prepareRunInstance(server, dungeonDimension, party, DungeonDifficulty.Profile.LEGACY);
    }
    public static InstancePreparation prepareRunInstance(MinecraftServer server,
            net.minecraft.resources.ResourceKey<Level> dungeonDimension, Collection<UUID> party, DungeonDifficulty.Profile profile) {
        String blocker = getStartRunBlocker(server, dungeonDimension, party);
        if (blocker != null) return new PreparationError(blocker);
        DungeonDefinition definition = DungeonDefinitions.byDimension(dungeonDimension).orElse(null);
        if (definition == null) return new PreparationError("No logical dungeon definition is registered for " + dungeonDimension.location());
        int slot = DungeonRunRegistryData.get(server).firstAvailableSlot().orElse(-1);
        if (slot < 1) return new PreparationError("All dungeon instance slots are occupied.");
        return DungeonInstanceWorlds.get(server).prepare(definition, slot, profile);
    }

    public static String startRun(MinecraftServer server,
                                  net.minecraft.resources.ResourceKey<Level> selectorDimension,
                                  long selectorPosLong,
                                  net.minecraft.resources.ResourceKey<Level> dungeonDimension,
                                  PreparedInstance prepared,
                                  Collection<ServerPlayer> players) {
        if (server == null || selectorDimension == null || dungeonDimension == null) {
            return "Server or dimension was null.";
        }

        DungeonDefinition def = DungeonDefinitions.byDimension(dungeonDimension).orElse(null);
        if (def == null) {
            return "No logical dungeon definition is registered for " + dungeonDimension.location();
        }
        if (prepared == null || prepared.definition() != def) return "Prepared dungeon instance did not match the selected dungeon.";

        List<ServerPlayer> party = new ArrayList<>();
        List<UUID> ids = new ArrayList<>();

        if (players != null) {
            for (ServerPlayer sp : players) {
                if (sp == null) continue;
                party.add(sp);
                ids.add(sp.getUUID());
            }
        }

        if (party.isEmpty()) {
            return "Cannot start a run with an empty party.";
        }

        String blocker = getStartRunBlocker(server, dungeonDimension, ids, false);
        if (blocker != null) return blocker;

        CompoundTag startup = new CompoundTag();
        List<DungeonPlayerRunSnapshot> snapshots = new ArrayList<>(party.size());
        for (ServerPlayer sp : party) {
            sp.closeContainer();
            if (!sp.isAlive() || !net.goui.cosmicdungeon.transaction.InventoryTransactionGuard.beforeInventoryChange(sp))
                return "Party inventory recovery must finish before entry.";
            var image = new CompoundTag();
            image.putFloat(DungeonRunHealth.ORIGINAL, sp.getHealth());
            image.put("inventory", ChopTravelRecovery.saveInventory(sp));
            image.put("ownership", ChopOwnershipData.get(server).image(sp.getUUID()));
            var entitlement = ChopOwnershipData.get(server).entry(sp.getUUID());
            if (entitlement != null && (entitlement.deliver() || entitlement.runId() != 0))
                return "Collect your pending Chop before starting another dungeon.";
            startup.put(sp.getStringUUID(), image);
            snapshots.add(def == DungeonDefinitions.DUNGEON_1 ? ChopOwnershipService.snapshotForRun(sp,snapshotPlayer(sp)) : snapshotPlayer(sp));
        }

        long runId = DungeonRunRegistryData.get(server).startRun(
                prepared.runId(), selectorDimension,
                selectorPosLong,
                def,
                prepared.slot(),
                prepared.dimensions().values().stream().map(key -> key.location().toString()).toList(),
                ids,
                snapshots
        );

        if (runId <= 0L) {
            return "Run registration failed.";
        }

        if (def == DungeonDefinitions.DUNGEON_1) {
            var registry = DungeonRunRegistryData.get(server);
            registry.prepareStartup(runId, startup);
            if (!registry.flushVerified()) return "Entry preparation could not be verified; the roster and snapshots remain reserved.";
            for (var member : party) {
                var ownership = ChopOwnershipData.get(server);
                ownership.bindRun(member.getUUID(), runId);
                if (!ownership.flushVerified()) {
                    finishRun(server, runId, DungeonResetReason.ABANDONED, null);
                    return "Chop entry ownership needs recovery; startup rollback queued.";
                }
            }
        }
        PlantFlagService.initializeRun(server, runId);
        net.goui.cosmicdungeon.dungeon.d1.D1RunData.get(server).clearRun(runId);
        DungeonRunRegistryData.get(server).getRun(runId).ifPresent(run -> {
            if (def == DungeonDefinitions.DUNGEON_1) {
                net.goui.cosmicdungeon.dungeon.d1.D1WatsonService.initialize(server, run);
            }
            net.goui.cosmicdungeon.dungeon.metrics.DungeonMetricsService.begin(server, run, true);
        });
        if (def == DungeonDefinitions.DUNGEON_1) party.forEach(net.goui.cosmicdungeon.dungeon.d1.D1Scoreboards::resetRun);
        party.forEach(member -> ConsoleEvents.emit(member, "Dungeon run started.", Feed.START));

        notifyDevelopers(server, Component.literal(
                "[DungeonLifecycle] Started run " + runId + " for " + def.id() + " in slot "
                        + prepared.slot() + " with " + party.size() + " player(s)."
        ).withStyle(ChatFormatting.AQUA));

        return null;
    }

    public static void onPlayerExitedThroughResetRift(ServerLevel sourceLevel, ServerPlayer sp) {
        if (sourceLevel == null || sp == null) return;

        MinecraftServer server = sourceLevel.getServer();
        if (server == null) return;

        DungeonRunRegistryData runs = DungeonRunRegistryData.get(server);
        Optional<DungeonRunRegistryData.RunRecord> opt = runs.findRunForPlayer(sp.getUUID());
        if (opt.isEmpty()) return;

        DungeonRunRegistryData.RunRecord run = opt.get();
        if (run.stateEnum() != DungeonRunState.ACTIVE) return;
        if (!run.containsDimension(sourceLevel.dimension())) return;
        if (run.dungeonId().equals("dungeon_1")) {
            // Q&A D23: Watson hand-in is the only success path. An exit ends this instance.
            finishRun(server, run.runId(), DungeonResetReason.ABANDONED, null);
            return;
        }

        clearPlayerInventory(sp);

        runs.markCompletionExited(run.runId(), sp.getUUID());

        DungeonRunRegistryData.RunRecord updated = runs.getRun(run.runId()).orElse(run);
        if (allOnlineTrackedPlayersCompletionExited(server, updated)) {
            finishRun(server, updated.runId(), DungeonResetReason.COMPLETED, null);
        }
    }

    public static void evaluateActiveRuns(MinecraftServer server) {
        if (server == null) return;

        DungeonRunRegistryData runs = DungeonRunRegistryData.get(server);
        List<DungeonRunRegistryData.RunRecord> list = runs.listAllRuns();

        for (DungeonRunRegistryData.RunRecord run : list) {
            if (run.stateEnum() != DungeonRunState.ACTIVE) continue;

            if (shouldAbandonRun(server, run)) {
                finishRun(server, run.runId(), DungeonResetReason.ABANDONED, null);
            }
        }
    }

    public static void recoverInstancePoolOnServerStarted(MinecraftServer server) {
        if (server == null) return;
        PENDING_RESETS.clear();
        DungeonRunRegistryData runs = DungeonRunRegistryData.get(server);
        for (DungeonRunRegistryData.RunRecord run : runs.listAllRuns()) {
            if (run.stateEnum() == DungeonRunState.PREPARING) {
                DungeonInstanceWorlds.get(server).discardPreparation(run.runId());
                continue;
            }
            if (run.instanceSlot() > 0 && DungeonInstanceSlots.unique(run) && !runs.retiring(run.runId())) {
                try { DungeonInstanceWorlds.get(server).restore(run); }
                catch (Exception error) {
                    notifyDevelopers(server, Component.literal("[DungeonLifecycle] Run " + run.runId()
                            + " could not reopen; recovery remains held: " + error.getMessage()).withStyle(ChatFormatting.RED));
                    com.mojang.logging.LogUtils.getLogger().error("[DungeonInstance] Existing run {} could not reopen", run.runId(), error);
                    continue;
                }
            }
            if (run.dungeonId().equals("dungeon_1")
                    && net.goui.cosmicdungeon.dungeon.d1.D1RunData.get(server).sealed(run.runId())) continue;
            if (runs.starting(run.runId()) && run.stateEnum() == DungeonRunState.ACTIVE) {
                finishRun(server, run.runId(), DungeonResetReason.ABANDONED, null);
                continue;
            }
            if (run.instanceSlot() == 0
                    && (run.stateEnum() == DungeonRunState.ACTIVE || run.stateEnum() == DungeonRunState.RESETTING)) {
                DungeonDefinition definition = DungeonDefinitions.byId(run.dungeonId()).orElse(null);
                int slot = runs.firstAvailableSlot().orElse(-1);
                if (definition == null || slot < 1) {
                    notifyDevelopers(server, Component.literal("[DungeonLifecycle] Could not migrate legacy active run "
                            + run.runId() + " into an instance slot.").withStyle(ChatFormatting.RED));
                    continue;
                }
                DungeonWorldSnapshotService.SnapshotResult refreshed = DungeonWorldSnapshotService.refreshInstanceSlot(server, definition, slot);
                if (refreshed instanceof DungeonWorldSnapshotService.SnapshotResult.Error error
                        || !runs.assignInstance(run.runId(), slot,
                        DungeonInstanceSlots.mapping(definition, slot).values().stream().map(k -> k.location().toString()).toList())) {
                    String detail = refreshed instanceof DungeonWorldSnapshotService.SnapshotResult.Error error ? error.message() : "slot assignment failed";
                    notifyDevelopers(server, Component.literal("[DungeonLifecycle] Legacy run migration failed: " + detail)
                            .withStyle(ChatFormatting.RED));
                    continue;
                }
                net.goui.cosmicdungeon.rift.RiftRegistryData.get(server)
                        .copyTemplatePortals(DungeonInstanceSlots.mapping(definition, slot));
            }
        }
        for (DungeonRunRegistryData.RunRecord run : runs.listAllRuns()) {
            if ((run.stateEnum() == DungeonRunState.RESETTING || (run.stateEnum() == DungeonRunState.FAILED && runs.retiring(run.runId()))) && run.instanceSlot() > 0) {
                DungeonResetReason reason;
                try { reason = DungeonResetReason.valueOf(run.resetReason()); }
                catch (RuntimeException ignored) { reason = DungeonResetReason.ABANDONED; }
                queueReset(server, run.dungeonId(), run.runId(), reason, run.instanceSlot(), null, RESET_RETRY_DELAY_TICKS);
            }
        }
    }

    public static void abortActiveRunForPlayer(ServerPlayer player) {
        findActiveRunForPlayer(player).ifPresent(run -> finishRun(player.level().getServer(), run.runId(), DungeonResetReason.ABANDONED, null));
    }

    public static boolean performPendingRecoveryIfNeeded(ServerPlayer sp) {
        if (sp == null || !(sp.level() instanceof ServerLevel sl)) return false;

        MinecraftServer server = sl.getServer();
        if (server == null) return false;

        if (DungeonInventoryHandoffs.blocked(sp)) return DungeonInventoryHandoffs.reconcile(sp);
        if(!net.goui.cosmicdungeon.transaction.InventoryTransactionGuard.beforeInventoryChange(sp))return false;
        PendingDungeonRecoveryData pending = PendingDungeonRecoveryData.get(server);
        Optional<PendingDungeonRecoveryData.RecoveryRecord> opt = pending.get(sp.getUUID());
        if (opt.isEmpty()) return false;

        PendingDungeonRecoveryData.RecoveryRecord rec = opt.get();
        DungeonDefinition def = DungeonDefinitions.byId(rec.dungeonId()).orElse(null);

        applyRecoveryToLivePlayer(
                server,
                sp,
                def,
                new DungeonPlayerRunSnapshot(rec.playerId(), rec.inventoryNbt()),
                true,
                rec.reason(),
                rec.runId()
        );

        pending.remove(sp.getUUID());

        notifyDevelopers(server, Component.literal(
                "[DungeonLifecycle] Applied pending recovery for " + sp.getName().getString()
                        + " from " + rec.dungeonId() + " (" + rec.reason() + ")."
        ).withStyle(ChatFormatting.YELLOW));

        return true;
    }

    public static DungeonWorldSnapshotService.SnapshotResult manualReset(MinecraftServer server,
                                                                         String dungeonId,
                                                                         String snapshotIdOrNull) {
        if (server == null || dungeonId == null || dungeonId.isBlank()) {
            return new DungeonWorldSnapshotService.SnapshotResult.Error("Server or dungeon id was null.");
        }

        DungeonDefinition def = DungeonDefinitions.byId(dungeonId).orElse(null);
        if (def == null) {
            return new DungeonWorldSnapshotService.SnapshotResult.Error("Unknown dungeon: " + dungeonId);
        }

        evacuatePlayersInDungeon(server, def, "Dungeon reset queued. You were moved to safety.");
        long runId = -1L; // Template maintenance never mutates or completes leased instance runs.
        queueReset(server, def.id(), runId, DungeonResetReason.MANUAL, 0, snapshotIdOrNull, 0L);

        notifyDevelopers(server, Component.literal(
                "[DungeonLifecycle] Manual reset queued for " + def.id()
                        + (snapshotIdOrNull == null || snapshotIdOrNull.isBlank()
                        ? " (latest snapshot)"
                        : " (" + snapshotIdOrNull + ")")
        ).withStyle(ChatFormatting.YELLOW));

        processPendingResets(server);
        PendingReset pending = PENDING_RESETS.get("template-" + def.id());
        if (pending != null) {
            return new DungeonWorldSnapshotService.SnapshotResult.Error(
                    "Reset is still pending for " + def.id()
                            + " (attemptsRemaining=" + pending.attemptsRemaining() + ")."
            );
        }

        return new DungeonWorldSnapshotService.SnapshotResult.Ok("(completed)", null);
    }

    public static void sendRunDiagnosticsTo(CommandSourceStack source, String dungeonIdOrNull) {
        if (source == null) return;

        MinecraftServer server = source.getServer();
        DungeonRunRegistryData runs = DungeonRunRegistryData.get(server);

        List<DungeonRunRegistryData.RunRecord> list = (dungeonIdOrNull == null || dungeonIdOrNull.isBlank())
                ? runs.listAllRuns()
                : runs.listRunsForDungeon(dungeonIdOrNull);

        if (list.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No tracked dungeon runs."), false);
            return;
        }

        for (DungeonRunRegistryData.RunRecord run : list) {
            int onlineTracked = 0;
            for (UUID id : run.orderedPlayers()) {
                if (server.getPlayerList().getPlayer(id) != null) {
                    onlineTracked++;
                }
            }

            int pending = 0;
            for (var rec : PendingDungeonRecoveryData.get(server).listAll()) {
                if (rec.runId() == run.runId()) pending++;
            }

            final int onlineTrackedFinal = onlineTracked;
            final int pendingFinal = pending;

            source.sendSuccess(() -> Component.literal(
                    "Run " + run.runId()
                            + " | dungeon=" + run.dungeonId()
                            + " | state=" + run.state()
                            + " | tracked=" + run.orderedPlayers().size()
                            + " | online=" + onlineTrackedFinal
                            + " | completionExited=" + run.completionExitedPlayers().size()
                            + " | pendingRecovery=" + pendingFinal
            ), false);

            List<String> names = new ArrayList<>();
            for (UUID id : run.orderedPlayers()) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                names.add(p != null ? p.getName().getString() : id.toString());
            }

            source.sendSuccess(() -> Component.literal("  members=" + names), false);
            source.sendSuccess(() -> Component.literal("  dimensions=" + run.dungeonDimensionIds()), false);
        }
    }

    /** Failed outcome for one leased instance; existing guards and durable handoffs remain authoritative. */
    public static boolean forfeitRun(MinecraftServer server, long runId) {
        var runs = DungeonRunRegistryData.get(server);
        var run = runs.getRun(runId).orElse(null);
        if (run == null || run.stateEnum() != DungeonRunState.ACTIVE || runs.starting(runId)) return false;
        finishRun(server, runId, DungeonResetReason.ABANDONED, null);
        var updated = runs.getRun(runId).orElse(null);
        return updated != null && updated.stateEnum() == DungeonRunState.RESETTING
                && updated.resetReason().equals(DungeonResetReason.ABANDONED.name());
    }

    public static boolean resolveD1Run(MinecraftServer server, long runId, boolean success) {
        var run = DungeonRunRegistryData.get(server).getRun(runId).orElse(null);
        if (run == null || !run.dungeonId().equals("dungeon_1") || run.stateEnum() != DungeonRunState.ACTIVE) return false;
        finishRun(server, runId, success ? DungeonResetReason.COMPLETED : DungeonResetReason.ABANDONED, null);
        var updated = DungeonRunRegistryData.get(server).getRun(runId).orElse(null);
        return updated != null && updated.stateEnum() == DungeonRunState.RESETTING
                && updated.resetReason().equals(success ? "COMPLETED" : "ABANDONED");
    }

    private static void finishRun(MinecraftServer server,
                                  long runId,
                                  DungeonResetReason reason,
                                  String explicitSnapshotIdOrNull) {
        if (server == null || runId <= 0L) return;

        DungeonRunRegistryData runs = DungeonRunRegistryData.get(server);
        DungeonRunRegistryData.RunRecord run = runs.getRun(runId).orElse(null);
        if (run == null) return;
        if (run.stateEnum() == DungeonRunState.RESETTING) return;
        if (run.dungeonId().equals("dungeon_1")
                && !net.goui.cosmicdungeon.dungeon.d1.D1WatsonRecovery.permitsCleanup(server, runId, reason.name())) return;

        if(!ChopTravelRecovery.readyForCleanup(server,run.orderedPlayers())){
            notifyDevelopers(server,Component.literal("[DungeonLifecycle] Chop travel recovery is pending; run and inventory escrow retained."));
            return;
        }
        var hireAccounts=net.goui.cosmicdungeon.economy.PlayerCurrencyData.get(server);
        if(!run.mercenaries().isEmpty()){
            hireAccounts.settleMercenaryFees(runId,!runs.starting(runId));
            if(!hireAccounts.flushVerified())return;
        }
        runs.setState(runId, DungeonRunState.RESETTING, reason);
        if (!runs.flushVerified()) {
            notifyDevelopers(server, Component.literal("[DungeonLifecycle] Reset decision needs save recovery; run and inventories retained."));
            queueReset(server, run.dungeonId(), runId, reason, run.instanceSlot(), explicitSnapshotIdOrNull, RESET_RETRY_DELAY_TICKS);
            return;
        }
        DungeonRunRegistryData.RunRecord resetting = runs.getRun(runId).orElse(run);

        DungeonDefinition def = DungeonDefinitions.byId(resetting.dungeonId()).orElse(null);
        if (def == null) {
            notifyDevelopers(server, Component.literal(
                    "[DungeonLifecycle] Reset failed: unknown dungeon definition for " + resetting.dungeonId()
            ).withStyle(ChatFormatting.RED));
            return;
        }

        if (def != DungeonDefinitions.DUNGEON_1) evacuatePlayersInRun(server, resetting, "Dungeon run reset queued. You were moved to safety.");
        if(def == DungeonDefinitions.DUNGEON_1)performMemberCleanup(server,resetting,reason);
        queueReset(server, def.id(), resetting.runId(), reason, resetting.instanceSlot(), explicitSnapshotIdOrNull, RESET_RETRY_DELAY_TICKS);

        notifyDevelopers(server, Component.literal(
                "[DungeonLifecycle] " + reason + " reset queued for " + def.id()
        ).withStyle(ChatFormatting.YELLOW));
    }

    private static void evacuatePlayersInDungeon(MinecraftServer server,
                                                 DungeonDefinition def,
                                                 String message) {
        if (server == null || def == null) return;

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!def.containsDimension(p.level().dimension())) continue;

            teleportToSafeOverworld(p);

            if (message != null && !message.isBlank()) {
                p.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    private static void evacuatePlayersInRun(MinecraftServer server,
                                             DungeonRunRegistryData.RunRecord run,
                                             String message) {
        if (server == null || run == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!run.containsDimension(player.level().dimension())) continue;
            teleportToSafeOverworld(player);
            if (message != null && !message.isBlank()) {
                player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    private static void performMemberCleanup(MinecraftServer server,
                                             DungeonRunRegistryData.RunRecord run,
                                             DungeonResetReason reason) {
        if (server == null || run == null) return;
        if (run.dungeonId().equals("dungeon_1")
                && !net.goui.cosmicdungeon.dungeon.d1.D1WatsonRecovery.permitsCleanup(server, run.runId(), reason.name())) return;
        if (!net.goui.cosmicdungeon.crafting.SharedCraftTransactions.readyForCleanup(server, run.orderedPlayers())) return;
        if (!net.goui.cosmicdungeon.dungeon.metrics.DungeonMetricsService.finish(server, run,
                net.goui.cosmicdungeon.dungeon.metrics.DungeonMetricsService.outcome(server, run, reason))) return;
        if (!DungeonDeathRecovery.prepare(server, run, reason)) return;
        var d1=net.goui.cosmicdungeon.dungeon.d1.D1RunData.get(server);
        if (run.dungeonId().equals("dungeon_1")) {
            if (!net.goui.cosmicdungeon.dungeon.d1.D1WatsonRecovery.permitsCleanup(server, run.runId(), reason.name())) return;
            if (!net.goui.cosmicdungeon.transaction.InventoryTransactionGuard.readyForCleanup(server, run.orderedPlayers())
                    || !net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrCompanions.preserveBeforeCleanup(server, run)) return;
            for (UUID owner : run.orderedPlayers())
                if (!DungeonInventoryHandoffs.cleanup(server, run, owner, reason.name())) return;
            DungeonRunProgressData.get(server).clearRun(run.runId());
            net.goui.cosmicdungeon.trade.TradeRecoveryData.get(server).clearRun(run.runId());
            d1.clearRun(run.runId());
            d1.setValue(run.runId(), "cleanup_done", "true");
            PendingDungeonRecoveryData.get(server).flushVerified();
            return;
        }
        if(!net.goui.cosmicdungeon.transaction.InventoryTransactionGuard.readyForCleanup(server,run.orderedPlayers())){
            notifyDevelopers(server,Component.literal("[DungeonLifecycle] Repair receipt recovery is pending; inventory cleanup retained.")
                    .withStyle(ChatFormatting.RED));return;
        }
        if(!net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrCompanions.preserveBeforeCleanup(server,run)){
            notifyDevelopers(server,Component.literal("[DungeonLifecycle] Companion save verification failed; run roster retained.")
                    .withStyle(ChatFormatting.RED));
            return;
        }

        DungeonRunProgressData progress = DungeonRunProgressData.get(server);
        PendingDungeonRecoveryData pending = PendingDungeonRecoveryData.get(server);
        DungeonDefinition def = DungeonDefinitions.byId(run.dungeonId()).orElse(null);

        if (reason == DungeonResetReason.COMPLETED) {
            for (UUID id : run.orderedPlayers()) {
                progress.markCompleted(id, run.dungeonId(), run.difficulty().tier());
            }
        }

        Set<UUID> seen = new HashSet<>();

        for (DungeonPlayerRunSnapshot snap : run.playerSnapshots()) {
            if (snap == null || snap.playerId() == null) continue;

            seen.add(snap.playerId());

            ServerPlayer online = server.getPlayerList().getPlayer(snap.playerId());
            if(online!=null)online.closeContainer();
            DungeonPlayerRunSnapshot cleanupSnapshot = recoverySnapshot(server, run, online, snap, reason);
            String recoveryReason = cleanupReason(reason, cleanupSnapshot != snap);
            if (online != null) {
                applyRecoveryToLivePlayer(server, online, def, cleanupSnapshot, false, recoveryReason, run.runId());
            } else {
                pending.put(new PendingDungeonRecoveryData.RecoveryRecord(
                        cleanupSnapshot.playerId(),
                        run.runId(),
                        run.dungeonId(),
                        recoveryReason,
                        cleanupSnapshot.inventoryNbt().copy()
                ));
            }
        }

        for (UUID id : run.orderedPlayers()) {
            if (seen.contains(id)) continue;

            ServerPlayer online = server.getPlayerList().getPlayer(id);
            DungeonPlayerRunSnapshot fallback = online == null
                    ? new DungeonPlayerRunSnapshot(id, new CompoundTag()) : snapshotPlayer(online);
            DungeonPlayerRunSnapshot cleanupSnapshot = recoverySnapshot(server, run, online, fallback, reason);
            String recoveryReason = cleanupReason(reason, cleanupSnapshot != fallback);
            if (online != null) {
                applyRecoveryToLivePlayer(server, online, def, cleanupSnapshot, false, recoveryReason, run.runId());
            } else {
                pending.put(new PendingDungeonRecoveryData.RecoveryRecord(
                        id,
                        run.runId(),
                        run.dungeonId(),
                        recoveryReason,
                        cleanupSnapshot.inventoryNbt().copy()
                ));
            }
        }

        progress.clearRun(run.runId());
        net.goui.cosmicdungeon.trade.TradeRecoveryData.get(server).clearRun(run.runId());
        d1.clearRun(run.runId());
        if(run.dungeonId().equals("dungeon_1"))d1.setValue(run.runId(),"cleanup_done","true");
    }

    private static DungeonPlayerRunSnapshot recoverySnapshot(MinecraftServer server,
            DungeonRunRegistryData.RunRecord run, ServerPlayer online,
            DungeonPlayerRunSnapshot fallback, DungeonResetReason reason) {
        // Close BEFORE removing the Village escrow; overflow must retain its true inventory scope.
        if (online != null) online.closeContainer();
        if (!run.dungeonId().equals("dungeon_1") || reason != DungeonResetReason.COMPLETED)
            return cleanupSnapshot(server, run, online, fallback);
        var escrow = DungeonInventoryEscrowData.get(server);
        var separated = escrow.get(run.runId(), fallback.playerId()).orElse(null);
        // Keep whichever inventory the player currently has. Store the other inventory durably.
        CompoundTag stored = separated == null ? fallback.inventoryNbt()
                : separated.outsideActive() ? separated.dungeonInventory() : separated.outsideInventory();
        net.goui.cosmicdungeon.dungeon.d1.D1StoredInventoryData.get(server)
                .stash(run.runId(), fallback.playerId(), stored);
        escrow.remove(run.runId(), fallback.playerId());
        return fallback;
    }

    private static DungeonPlayerRunSnapshot cleanupSnapshot(MinecraftServer server,
                                                              DungeonRunRegistryData.RunRecord run,
                                                              ServerPlayer online,
                                                              DungeonPlayerRunSnapshot fallback) {
        if (online != null) online.closeContainer();
        return FarrowsChopTravelService.takeOutsideInventoryForCleanup(
                        online, server, run.runId(), fallback.playerId())
                .map(inventory -> new DungeonPlayerRunSnapshot(fallback.playerId(), inventory))
                .orElse(fallback);
    }

    private static String cleanupReason(DungeonResetReason reason, boolean usedEscrow) {
        return reason == DungeonResetReason.COMPLETED && usedEscrow ? "COMPLETED_ESCROW" : reason.name();
    }

    private static void onSuccessfulReset(MinecraftServer server,
                                          DungeonDefinition def,
                                          long runId,
                                          DungeonResetReason reason) {
        DungeonRunRegistryData.RunRecord run = runId > 0L
                ? DungeonRunRegistryData.get(server).getRun(runId).orElse(null)
                : null;

        if (run != null && !net.goui.cosmicdungeon.crafting.SharedCraftTransactions.readyForCleanup(server, run.orderedPlayers())) {
            queueReset(server, run.dungeonId(), runId, reason, run.instanceSlot(), null, RESET_RETRY_DELAY_TICKS);
            return;
        }
        if (run != null && !net.goui.cosmicdungeon.dungeon.metrics.DungeonMetricsService.finish(server, run,
                net.goui.cosmicdungeon.dungeon.metrics.DungeonMetricsService.outcome(server, run, reason))) {
            queueReset(server, run.dungeonId(), runId, reason, run.instanceSlot(), null, RESET_RETRY_DELAY_TICKS);
            return;
        }
        if(run!=null&&run.dungeonId().equals("dungeon_1")
                &&!net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrRecovery.sourceCleared(server,runId)){
            queueReset(server,run.dungeonId(),runId,reason,run.instanceSlot(),null,RESET_RETRY_DELAY_TICKS);
            notifyDevelopers(server,Component.literal("[DungeonLifecycle] Companion reset receipt not verified; retry queued.")
                    .withStyle(ChatFormatting.RED));return;
        }
        if (run != null) {
            DoorPassageTracker.clearRecentForDimensions(run.dungeonDimensionIds());
            if (def != null && run.instanceSlot() > 0) {
                net.goui.cosmicdungeon.rift.RiftRegistryData.get(server)
                        .clearInstancePortals(run.dungeonDimensionIds());
            } else {
                net.goui.cosmicdungeon.rift.RiftRegistryData.get(server).rebuildForDimensions(server, run.dungeonDimensionIds());
            }
        } else if (def != null) {
            DoorPassageTracker.clearRecentForDimensions(def.dimensionIds());
            net.goui.cosmicdungeon.rift.RiftRegistryData.get(server).rebuildForDimensions(server, def.dimensionIds());
        } else {
            DoorPassageTracker.clearAllRecent();
        }

        // Pre-entry invited parties are separate from this completed run. Clearing by selector
        // would cancel unrelated queued groups using the same Starting Area block.

        if (runId > 0L) {
            PlantFlagService.clearForRun(server, runId);
            var registry = DungeonRunRegistryData.get(server);
            if (!registry.retireVerified(runId)) {
                if (run != null) queueReset(server, run.dungeonId(), runId, reason, run.instanceSlot(), null, RESET_RETRY_DELAY_TICKS);
                notifyDevelopers(server, Component.literal("[DungeonLifecycle] Run retirement save failed; its slot remains held and retry is queued."));
                return;
            }
            if (!net.goui.cosmicdungeon.dungeon.d1.D1RunData.get(server).retireOutcomeVerified(runId)) {
                notifyDevelopers(server, Component.literal("[DungeonLifecycle] Watson retirement is pending; owner receipts remain protected."));
            }
            net.goui.cosmicdungeon.economy.PlayerCurrencyData.get(server).clearRunReceipts(runId);
            DungeonRunProgressData.get(server).clearRun(runId);
            net.goui.cosmicdungeon.dungeon.d1.D1RunData.get(server).clearRun(runId);
            if (run != null && run.dungeonId().equals("dungeon_1")) {
                for (UUID id : run.orderedPlayers()) {
                    var player = server.getPlayerList().getPlayer(id);
                    if (player != null) net.goui.cosmicdungeon.dungeon.d1.D1StoredInventoryData.get(server).claim(player);
                }
            }
        }
    }

    private static boolean allOnlineTrackedPlayersCompletionExited(MinecraftServer server,
                                                                   DungeonRunRegistryData.RunRecord run) {
        int onlineTracked = 0;
        Set<UUID> exited = new HashSet<>(run.completionExitedPlayers());

        for (UUID id : run.orderedPlayers()) {
            if (server.getPlayerList().getPlayer(id) == null) continue;
            onlineTracked++;
            if (!exited.contains(id)) {
                return false;
            }
        }

        return onlineTracked > 0;
    }

    private static boolean shouldAbandonRun(MinecraftServer server,
                                            DungeonRunRegistryData.RunRecord run) {
        // Active instances intentionally survive logout, restart, and temporary travel to Main Village.
        // Completion rifts and explicit member removal remain the authoritative end conditions.
        return run.orderedPlayers().isEmpty();
    }

    private static DungeonPlayerRunSnapshot snapshotPlayer(ServerPlayer sp) {
        return new DungeonPlayerRunSnapshot(sp.getUUID(),ChopTravelRecovery.saveInventory(sp));
    }

    static void applyHandoffCleanup(ServerPlayer player, InventoryHandoffPlan plan) {
        var server = player.level().getServer();
        var overworld = server.overworld();
        var spawn = overworld.getLevelData().getRespawnData();
        var safe = net.goui.cosmicdungeon.rift.SafeTeleportUtil.findSafeTeleportPos(overworld, spawn.pos());
        if (safe == null || !player.teleportTo(overworld, safe.getX() + .5, safe.getY(), safe.getZ() + .5,
                Set.of(), spawn.yaw(), spawn.pitch(), false))
            throw new IllegalStateException("Cleanup destination is unavailable; handoff remains pending");
        net.goui.cosmicdungeon.item.identity.ProtectedItemRecovery.finishRun(player, plan.run(), plan.reason().equals("COMPLETED"));
        setPlayerRespawnTo(player, overworld, safe, spawn.yaw(), spawn.pitch());
        // Failed preparation returns the group to class-ready setup; its personally chosen class stays.
        if (!plan.reason().equals("STARTUP_ABORT")) clearTemporaryPlayerState(player);
        BloomSharedAdvancements.clearTemporaryBloomProgress(server, player);
        net.goui.cosmicdungeon.dungeon.d1.D1Scoreboards.resetRun(player);
        MetalmancerResonanceTracker.clearForPlayer(player.getUUID());
        // D1 has no Metalmancer golems. Deferred D2 cleanup remains in the existing non-D1 path.
    }

    /** Commit after the entry loadout, full HP, and location are durable for every member. */
    public static boolean completeStartup(MinecraftServer server, long runId) {
        var runs = DungeonRunRegistryData.get(server);
        var run = runs.getRun(runId).orElse(null);
        if (run == null || !runs.starting(runId) || run.stateEnum() != DungeonRunState.ACTIVE) return false;
        for (UUID owner : run.orderedPlayers()) {
            var p = server.getPlayerList().getPlayer(owner);
            if (p == null || !p.isAlive() || !p.connection.isAcceptingMessages()
                    || !run.containsDimension(p.level().dimension()) || !runs.hasStartupHealth(runId, owner)) return false;
            DungeonRunHealth.fill(p);
            if (!net.goui.cosmicdungeon.transaction.PlayerSaveProof.saveWithLocation(p)) return false;
        }
        server.saveEverything(true, true, true);
        if(!runs.completeStartupVerified(runId))return false;
        var accounts=net.goui.cosmicdungeon.economy.PlayerCurrencyData.get(server);
        if(!run.mercenaries().isEmpty()){
            try {
                accounts.settleMercenaryFees(runId,true);
                if(!accounts.flushVerified())com.mojang.logging.LogUtils.getLogger().error("Mercenary payment save needs retry for successful run {}",runId);
            }catch(RuntimeException failure){
                com.mojang.logging.LogUtils.getLogger().error("Successful run retains reserved mercenary fees for recovery: "+runId,failure);
            }
        }
        return true;
    }

    private static void applyRecoveryToLivePlayer(MinecraftServer server,
                                                  ServerPlayer sp,
                                                  DungeonDefinition def,
                                                  DungeonPlayerRunSnapshot snapshot,
                                                  boolean forceTeleportToRecovery,
                                                  String reasonText,
                                                  long endingRunId) {
        if (sp == null) return;

        sp.closeContainer();

        boolean completedRun = DungeonResetReason.COMPLETED.name().equalsIgnoreCase(reasonText);
        net.goui.cosmicdungeon.item.identity.ProtectedItemRecovery.finishRun(
                sp, endingRunId, completedRun && def == DungeonDefinitions.DUNGEON_1);
        if (completedRun && def == DungeonDefinitions.DUNGEON_1) {
            // Current inventory is retained, including after offline recovery. Pre-entry inventory
            // is in D1StoredInventoryData, so full inventories never discard either set of belongings.
            resetPlayerRespawnToOverworldSpawn(sp);
        } else if (completedRun) {
            clearPlayerInventory(sp);
            resetPlayerRespawnToOverworldSpawn(sp);
        } else {
            restoreInventoryFromSnapshot(sp, snapshot == null ? new CompoundTag() : snapshot.inventoryNbt());
        }
        clearTemporaryPlayerState(sp);
        if (def == DungeonDefinitions.DUNGEON_1) DungeonRunHealth.afterCleanup(sp, reasonText, Optional.empty());
        BloomSharedAdvancements.clearTemporaryBloomProgress(server, sp);
        if (def == DungeonDefinitions.DUNGEON_1) net.goui.cosmicdungeon.dungeon.d1.D1Scoreboards.resetRun(sp);
        MetalmancerResonanceTracker.clearForPlayer(sp.getUUID());
        clearOwnedGolems(server, sp.getUUID());

        boolean playerInsideRun = DungeonRunRegistryData.get(server).findRunForPlayer(sp.getUUID())
                .map(run -> run.containsDimension(sp.level().dimension())).orElse(false);
        if (forceTeleportToRecovery || playerInsideRun) {
            teleportToSafeOverworld(sp);
        }

        ConsoleEvents.notice(sp, Component.literal("Dungeon run cleanup applied (" + reasonText + ").")
                        .withStyle(ChatFormatting.YELLOW), false, Feed.RESET,
                reasonText.startsWith("COMPLETED") ? Feed.COMPLETE : "ABANDONED".equals(reasonText) ? Feed.FORFEIT : Feed.RESET);
    }

    private static void restoreInventoryFromSnapshot(ServerPlayer sp, CompoundTag inventoryNbt) {
        if (sp == null) return;

        var list = ChopTravelRecovery.decode(sp, inventoryNbt == null ? new CompoundTag() : inventoryNbt);
        int size = list.size();

        for (int i = 0; i < size; i++) {
            sp.getInventory().setItem(i, list.get(i));
        }

        sp.getInventory().setChanged();
        sp.containerMenu.broadcastChanges();
    }

    public static void clearPlayerInventory(ServerPlayer sp) {
        if (sp == null) return;
        sp.getInventory().clearContent();
        sp.inventoryMenu.broadcastChanges();
        sp.containerMenu.broadcastChanges();
    }

    public static void setPlayerRespawnTo(ServerPlayer sp, ServerLevel level, BlockPos pos, float yaw, float pitch) {
        if (sp == null || level == null || pos == null) return;
        sp.setRespawnPosition(
                new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(level.dimension(), pos, yaw, pitch), true),
                false
        );
    }

    public static void resetPlayerRespawnToOverworldSpawn(ServerPlayer sp) {
        if (sp == null || !(sp.level() instanceof ServerLevel current)) return;

        MinecraftServer server = current.getServer();
        if (server == null) return;

        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) return;

        var rd = overworld.getLevelData().getRespawnData();
        BlockPos safe = ensureStandable(overworld, rd.pos());
        setPlayerRespawnTo(sp, overworld, safe, rd.yaw(), rd.pitch());
    }

    private static void clearTemporaryPlayerState(ServerPlayer sp) {
        if (sp == null) return;

        CompoundTag pd = sp.getPersistentData();
        CompoundTag root = pd.getCompoundOrEmpty(ClassData.ROOT_TAG).copy();

        root.putString(ClassData.KEY_CLASS_ID, ClassKeys.CLASS_ID_NONE);
        root.remove(ClassData.KEY_EXTRA);
        root.remove(KEY_METALMANCER_ROOT);
        root.remove(KEY_PENDING_SELECTOR);
        root.remove(KEY_RUN_TEMP);

        pd.put(ClassData.ROOT_TAG, root);

        ClassNet.sendFullTo(sp);
    }

    private static void clearOwnedGolems(MinecraftServer server, UUID ownerId) {
        if (server == null || ownerId == null) return;

        for (ServerLevel level : server.getAllLevels()) {
            AABB search = new AABB(
                    -30_000_000D, level.getMinY(), -30_000_000D,
                    30_000_000D, level.getMaxY(),  30_000_000D
            );

            List<MetalmancerGolemEntity> golems = level.getEntitiesOfClass(
                    MetalmancerGolemEntity.class,
                    search,
                    g -> g.isAlive() && ownerId.equals(g.getOwnerId())
            );

            for (MetalmancerGolemEntity golem : golems) {
                golem.discard();
            }
        }
    }

    public static void teleportToMainWorldSpawn(ServerPlayer sp) {
        teleportToSafeOverworld(sp);
    }

    private static void teleportToSafeOverworld(ServerPlayer sp) {
        if (sp == null || !(sp.level() instanceof ServerLevel current)) return;

        MinecraftServer server = current.getServer();
        if (server == null) return;

        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) return;

        var rd = overworld.getLevelData().getRespawnData();
        BlockPos safe = ensureStandable(overworld, rd.pos());

        sp.teleportTo(
                overworld,
                safe.getX() + 0.5D,
                safe.getY(),
                safe.getZ() + 0.5D,
                Set.of(),
                rd.yaw(),
                rd.pitch(),
                false
        );
    }

    private static BlockPos ensureStandable(ServerLevel level, BlockPos pos) {
        if (isStandable(level, pos)) return pos;

        BlockPos.MutableBlockPos m = pos.mutable();
        int minY = level.getMinY();
        int maxY = minY + level.getLogicalHeight() - 1;

        for (int y = Math.max(minY + 1, m.getY()); y < maxY - 1; y++) {
            m.setY(y);
            if (isStandable(level, m)) return m.immutable();
        }

        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
        m.set(pos.getX(), Math.max(surfaceY, minY + 1), pos.getZ());

        for (int y = m.getY(); y < Math.min(m.getY() + 8, maxY - 1); y++) {
            m.setY(y);
            if (isStandable(level, m)) return m.immutable();
        }

        return m.immutable();
    }
    public static void processPendingResets(MinecraftServer server) {
        if (server == null || PENDING_RESETS.isEmpty()) return;

        long nowTick = 0L;
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld != null) {
            nowTick = overworld.getGameTime();
        }

        List<String> ready = new ArrayList<>();
        for (var e : PENDING_RESETS.entrySet()) {
            PendingReset pr = e.getValue();
            if (nowTick >= pr.nextAttemptTick()) {
                ready.add(e.getKey());
            }
        }

        for (String resetKey : ready) {
            PendingReset pr = PENDING_RESETS.get(resetKey);
            if (pr == null) continue;

            var companionRun=pr.runId()>0?DungeonRunRegistryData.get(server).getRun(pr.runId()).orElse(null):null;
            if(companionRun!=null){
                boolean repairsReady=(!companionRun.dungeonId().equals("dungeon_1")
                        || (net.goui.cosmicdungeon.dungeon.d1.D1WatsonRecovery.permitsCleanup(server, companionRun.runId(), pr.reason().name())
                        && DungeonRunRegistryData.get(server).flushVerified()))
                        && net.goui.cosmicdungeon.transaction.InventoryTransactionGuard.readyForCleanup(server,companionRun.orderedPlayers());
                repairsReady = repairsReady && DungeonRunRegistryData.get(server).flushVerified()
                        && net.goui.cosmicdungeon.dungeon.metrics.DungeonMetricsService.finish(server, companionRun,
                                net.goui.cosmicdungeon.dungeon.metrics.DungeonMetricsService.outcome(server, companionRun, pr.reason()));
                if(repairsReady&&companionRun.dungeonId().equals("dungeon_1"))performMemberCleanup(server,companionRun,pr.reason());
                if(!repairsReady||(companionRun.dungeonId().equals("dungeon_1")
                        && (net.goui.cosmicdungeon.dungeon.d1.D1RunData.get(server).values(companionRun.runId(),"cleanup_done").isEmpty()
                        || companionRun.dungeonDimensionIds().stream().anyMatch(dim -> !DungeonInventoryHandoffs.dimensionReady(server, dim))))){
                    // Outstanding ownership recovery is a hold, never permission to purge a world.
                    PENDING_RESETS.put(resetKey,new PendingReset(pr.dungeonId(),pr.runId(),pr.reason(),pr.instanceSlot(),
                            pr.snapshotIdOrNull(),nowTick+RESET_RETRY_DELAY_TICKS,pr.attemptsRemaining()));continue;
                }
            }
            if(companionRun!=null && !DungeonRunRegistryData.get(server).retiring(companionRun.runId())
                    && !net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrRecovery.prepareReset(server,companionRun)){
                // Chunk loading/archive preparation is progress, not a failed filesystem reset.
                PENDING_RESETS.put(resetKey,new PendingReset(pr.dungeonId(),pr.runId(),pr.reason(),pr.instanceSlot(),
                        pr.snapshotIdOrNull(),nowTick+1,pr.attemptsRemaining()));
                continue;
            }
            DungeonDefinition resetDefinition = DungeonDefinitions.byId(pr.dungeonId()).orElse(null);
            DungeonWorldSnapshotService.SnapshotResult result = pr.instanceSlot() > 0 && resetDefinition != null
                    ? DungeonInstanceWorlds.get(server).retire(companionRun)
                    : (pr.snapshotIdOrNull() == null || pr.snapshotIdOrNull().isBlank())
                            ? DungeonWorldSnapshotService.resetToLatest(server, pr.dungeonId())
                            : DungeonWorldSnapshotService.resetToSnapshot(server, pr.dungeonId(), pr.snapshotIdOrNull());

            if (result instanceof DungeonWorldSnapshotService.SnapshotResult.Ok ok) {
                PENDING_RESETS.remove(resetKey);

                if (pr.runId() > 0L) {
                    DungeonRunRegistryData runs = DungeonRunRegistryData.get(server);
                    runs.getRun(pr.runId()).ifPresent(run -> performMemberCleanup(server, run, pr.reason()));
                }

                DungeonDefinition def = DungeonDefinitions.byId(pr.dungeonId()).orElse(null);
                onSuccessfulReset(server, def, pr.runId(), pr.reason());

                notifyDevelopers(server, Component.literal(
                        "[DungeonLifecycle] " + pr.reason() + " reset complete for "
                                + pr.dungeonId() + " -> " + ok.snapshotId()
                ).withStyle(ChatFormatting.GREEN));

                continue;
            }

            DungeonWorldSnapshotService.SnapshotResult.Error err =
                    (DungeonWorldSnapshotService.SnapshotResult.Error) result;

            int remaining = pr.attemptsRemaining() - 1;
            if (remaining > 0) {
                PENDING_RESETS.put(resetKey, new PendingReset(
                        pr.dungeonId(),
                        pr.runId(),
                        pr.reason(),
                        pr.instanceSlot(),
                        pr.snapshotIdOrNull(),
                        nowTick + RESET_RETRY_DELAY_TICKS,
                        remaining
                ));

                notifyDevelopers(server, Component.literal(
                        "[DungeonLifecycle] Reset retry scheduled for " + pr.dungeonId()
                                + " (" + remaining + " attempts left): " + err.message()
                ).withStyle(ChatFormatting.GOLD));
            } else {
                PENDING_RESETS.remove(resetKey);

                if (pr.runId() > 0L) {
                    DungeonRunRegistryData runs = DungeonRunRegistryData.get(server);
                    runs.setState(pr.runId(), DungeonRunState.FAILED, pr.reason());
                    runs.getRun(pr.runId()).ifPresent(run -> performMemberCleanup(server, run, pr.reason()));
                }

                notifyDevelopers(server, Component.literal(
                        "[DungeonLifecycle] Reset failed permanently for " + pr.dungeonId()
                                + ": " + err.message()
                                + " | player cleanup was still applied; world contents may remain dirty."
                ).withStyle(ChatFormatting.RED));
            }
        }
    }

    private static void queueReset(MinecraftServer server,
                                   String dungeonId,
                                   long runId,
                                   DungeonResetReason reason,
                                   int instanceSlot,
                                   String snapshotIdOrNull,
                                   long initialDelayTicks) {
        long nowTick = 0L;
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld != null) {
            nowTick = overworld.getGameTime();
        }

        String resetKey = instanceSlot > 0 ? "slot-" + instanceSlot : "template-" + dungeonId;
        PENDING_RESETS.put(resetKey, new PendingReset(
                dungeonId,
                runId,
                reason,
                instanceSlot,
                snapshotIdOrNull,
                nowTick + Math.max(0L, initialDelayTicks),
                RESET_MAX_ATTEMPTS
        ));
    }
    private static boolean isStandable(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        var feet = level.getBlockState(pos);
        var head = level.getBlockState(pos.above());

        boolean sturdyBelow = level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
        boolean noFluid = level.getFluidState(pos).isEmpty() && level.getFluidState(pos.above()).isEmpty();
        boolean emptySpace = feet.getCollisionShape(level, pos).isEmpty()
                && head.getCollisionShape(level, pos.above()).isEmpty();

        return sturdyBelow && noFluid && emptySpace;
    }

    private static void notifyDevelopers(MinecraftServer server, Component msg) {
        if (server == null || msg == null) return;

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (AccessPolicy.isDeveloper(p)) {
                p.sendSystemMessage(msg);
            }
        }
    }
}
