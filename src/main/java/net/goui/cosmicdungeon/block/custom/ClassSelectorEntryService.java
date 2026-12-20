package net.goui.cosmicdungeon.block.custom;

import com.mojang.logging.LogUtils;
import net.goui.cosmicdungeon.block.entity.ClassSelectorBlockEntity;
import net.goui.cosmicdungeon.dungeon.DungeonLifecycleService;
import net.goui.cosmicdungeon.dungeon.DungeonStartupSchematicPlan;
import net.goui.cosmicdungeon.dungeon.DungeonStartupSchematicPipeline;
import net.goui.cosmicdungeon.rift.RiftRegistryData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import java.util.*;

/** Existing slot/schematic pipeline, entered only with a server-locked invited roster. */
public final class ClassSelectorEntryService {
    private static final Logger LOGGER = LogUtils.getLogger();
    private ClassSelectorEntryService() {}
    private record TeleportTarget(ServerLevel level, BlockPos destinationPos) {}

    public static boolean enter(MinecraftServer server, net.goui.cosmicdungeon.npc.tamsin.D1PartyLobby.Anchor anchor,
                                List<UUID> ordered, Map<UUID, String> classes,
                                List<net.goui.cosmicdungeon.mercenary.MercenaryContract> hires,
                                net.goui.cosmicdungeon.dungeon.DungeonDifficulty.Profile difficulty,
                                java.util.function.BooleanSupplier validRoster) {
        if (!server.isSameThread() || !validRoster.getAsBoolean()) return false;
        try {
            return enterPrepared(server, anchor, ordered, classes, hires, difficulty, validRoster);
        } catch (RuntimeException failure) {
            LOGGER.error("D1 entry interrupted; registered rollback and saved inventories retained", failure);
            rollbackRegistered(server, ordered);
            return false;
        }
    }
    private static void rollbackRegistered(MinecraftServer server, List<UUID> ordered) {
        var runs = net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData.get(server);
        for (UUID owner : ordered) {
            var run = runs.findRunForPlayer(owner).orElse(null);
            if (run != null && runs.starting(run.runId())) {
                var online = server.getPlayerList().getPlayer(owner);
                if (online != null) { DungeonLifecycleService.abortActiveRunForPlayer(online); return; }
            }
        }
    }
    private static boolean enterPrepared(MinecraftServer server, net.goui.cosmicdungeon.npc.tamsin.D1PartyLobby.Anchor anchor,
            List<UUID> ordered, Map<UUID, String> classes, List<net.goui.cosmicdungeon.mercenary.MercenaryContract> hires, net.goui.cosmicdungeon.dungeon.DungeonDifficulty.Profile difficulty,
            java.util.function.BooleanSupplier validRoster) {
        ServerLevel selectorLevel = ClassSelectorTeleportUtil.resolveLevel(server, anchor.dimension());
        BlockPos selectorPos = BlockPos.of(anchor.selector());
        if (selectorLevel == null || !(selectorLevel.getBlockEntity(selectorPos) instanceof ClassSelectorBlockEntity csbe)) return false;
        int max = ordered.size()+hires.size();
        if(ordered.isEmpty()||!net.goui.cosmicdungeon.mercenary.MercenaryEntry.affordable(server,hires)){
            for(UUID id:ordered){var player=server.getPlayerList().getPlayer(id);if(player!=null)
                player.sendSystemMessage(Component.literal("Each hirer needs the mercenary fee available before entry."));}
            return false;
        }
        int nextSlot=ordered.size()+1;
        var hirers=new HashSet<UUID>();var identities=new HashSet<UUID>(ordered);
        for(var hire:hires)if(!ordered.contains(hire.hirer())||!hirers.add(hire.hirer())||!identities.add(hire.id())||hire.slot()!=nextSlot++)
            return false;
        if (!net.goui.cosmicdungeon.npc.tamsin.D1PartyRules.fits(max, 6)) return false;

        RiftRegistryData data = RiftRegistryData.get(server);

        List<RiftRegistryData.DestinationRecord> resolved = new ArrayList<>(max);
        List<Integer> missingSlots = new ArrayList<>();
        List<Integer> invalidSlots = new ArrayList<>();

        for (int slot = 1; slot <= max; slot++) {
            String name = csbe.getSlotDestination(slot);

            if (name == null || name.isBlank()) {
                name = csbe.getDestinationName();
            }

            if (name == null || name.isBlank()) {
                missingSlots.add(slot);
                resolved.add(null);
                continue;
            }

            var destOpt = data.getDestination(name);
            if (destOpt.isEmpty()) {
                invalidSlots.add(slot);
                resolved.add(null);
                continue;
            }

            RiftRegistryData.DestinationRecord dest = destOpt.get();
            resolved.add(dest);

            if (ClassSelectorTeleportUtil.resolveLevel(server, dest.dimensionId()) == null) {
                invalidSlots.add(slot);
            }
        }

        if (!missingSlots.isEmpty() || !invalidSlots.isEmpty()) {
            var m = Component.literal("Class Selector teleport not configured: ").withStyle(ChatFormatting.RED);

            if (!missingSlots.isEmpty()) {
                m = m.append(Component.literal("missing slots " + missingSlots).withStyle(ChatFormatting.YELLOW));
            }
            if (!invalidSlots.isEmpty()) {
                if (!missingSlots.isEmpty()) m = m.append(Component.literal("; ").withStyle(ChatFormatting.RED));
                m = m.append(Component.literal("invalid destinations for slots " + invalidSlots).withStyle(ChatFormatting.YELLOW));
            }

            for (UUID id : ordered) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p != null) p.sendSystemMessage(m);
            }

            return false;
        }

        RiftRegistryData.DestinationRecord firstDest = resolved.get(0);
        ServerLevel dungeonLevel = ClassSelectorTeleportUtil.resolveLevel(server, firstDest.dimensionId());
        if (dungeonLevel == null || !net.goui.cosmicdungeon.dungeon.DungeonDefinitions.DUNGEON_1.containsDimension(dungeonLevel.dimension())) {
            for (UUID id : ordered) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p != null) {
                    p.sendSystemMessage(Component.literal("Failed to resolve dungeon dimension.").withStyle(ChatFormatting.RED));
                }
            }
            return false;
        }

        List<ServerPlayer> finalParty = new ArrayList<>();
        for (UUID id : ordered) {
            if (finalParty.size() >= max) break;
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && p.connection.isAcceptingMessages() && p.isAlive() && !p.isSpectator() && p.level()==selectorLevel
                    && !net.goui.cosmicdungeon.auth.AccessPolicy.isDeveloper(p)
                    && ClassSelectorTeleportUtil.isReadyEligibleClass(classes.get(id))
                    && java.util.Objects.equals(classes.get(id),net.goui.cosmicdungeon.playerclass.api.ClassData.getClassId(p))) {
                finalParty.add(p);
            }
        }

        if (finalParty.size() != ordered.size()) {
            for (ServerPlayer p : finalParty) {
                p.sendSystemMessage(Component.literal("Party changed before teleport. Ready up again.").withStyle(ChatFormatting.RED));
            }
            return false;
        }

        if (!validRoster.getAsBoolean()) return false;
        try(var startupTiming=new net.goui.cosmicdungeon.dungeon.DungeonStartupTiming("party="+ordered.size()+" hires="+hires.size())){
        DungeonLifecycleService.InstancePreparation preparationResult =
                DungeonLifecycleService.prepareRunInstance(server, dungeonLevel.dimension(), ordered, difficulty);
        if (preparationResult instanceof DungeonLifecycleService.PreparationError preparationError) {
            Component msg = Component.literal(preparationError.message()).withStyle(ChatFormatting.RED);
            for (ServerPlayer p : finalParty) {
                p.sendSystemMessage(msg);
            }
            return false;
        }
        DungeonLifecycleService.PreparedInstance prepared = (DungeonLifecycleService.PreparedInstance) preparationResult;
        startupTiming.run(prepared.runId());
        try {
            if (!validRoster.getAsBoolean()) return false;
            List<TeleportTarget> teleportTargets = new ArrayList<>(max);
            for (RiftRegistryData.DestinationRecord destination : resolved) {
                ServerLevel templateLevel = ClassSelectorTeleportUtil.resolveLevel(server, destination.dimensionId());
                ServerLevel instanceLevel = templateLevel == null ? null : prepared.resolve(server, templateLevel.dimension());
                if (instanceLevel == null) {
                    for (ServerPlayer p : finalParty) {
                        p.sendSystemMessage(Component.literal("A class-selector destination is outside the selected dungeon template.")
                                .withStyle(ChatFormatting.RED));
                    }
                    return false;
                }
                teleportTargets.add(new TeleportTarget(instanceLevel,destination.pos()));
            }
            dungeonLevel = prepared.resolve(server, prepared.definition().primaryDimension());
            if (dungeonLevel == null) return false;

            List<String> orderedClasses = new ArrayList<>(finalParty.size());
            for (ServerPlayer partyMember : finalParty) {
                orderedClasses.add(classes.get(partyMember.getUUID()));
            }

            hires.forEach(h->orderedClasses.add(h.classId()));
            var slotOwners=new ArrayList<net.goui.cosmicdungeon.block.entity.ClassChestOwnership>();
            finalParty.forEach(player->slotOwners.add(new net.goui.cosmicdungeon.block.entity.ClassChestOwnership(
                    player.getUUID(),player.getGameProfile().name())));
            hires.forEach(h->slotOwners.add(new net.goui.cosmicdungeon.block.entity.ClassChestOwnership(h.id(),"Mercenary")));
            DungeonStartupSchematicPlan.StartupPastePlan pastePlan;
            try {
                pastePlan = DungeonStartupSchematicPlan.buildPlan(orderedClasses);
            } catch (IllegalArgumentException exception) {
                LOGGER.error("[DungeonStartupSchematics] Could not build the 36-operation startup plan.", exception);
                for (ServerPlayer p : finalParty) {
                    p.sendSystemMessage(Component.literal("Dungeon paste failed.").withStyle(ChatFormatting.RED));
                }
                return false;
            }

            DungeonStartupSchematicPipeline.PasteBatchResult pasteResult =
                    DungeonStartupSchematicPipeline.execute(dungeonLevel, pastePlan,
                            slotOwners);
            if (!(pasteResult instanceof DungeonStartupSchematicPipeline.PasteBatchSuccess success)
                    || success.completedOperations() != DungeonStartupSchematicPlan.EXPECTED_OPERATION_COUNT) {
                for (ServerPlayer p : finalParty) {
                    p.sendSystemMessage(Component.literal("Dungeon paste failed. Please try again.")
                            .withStyle(ChatFormatting.RED));
                }
                return false;
            }

            if (!validRoster.getAsBoolean()) return false;
            net.goui.cosmicdungeon.door.InstanceDoors.pasted(dungeonLevel);
            finalParty.forEach(ServerPlayer::closeContainer);
            long registrationStart=net.goui.cosmicdungeon.dungeon.DungeonStartupTiming.start();
            String err;
            try{err = DungeonLifecycleService.startRun(
                    server,
                    selectorLevel.dimension(),
                    selectorPos.asLong(),
                    prepared.definition().primaryDimension(),
                    prepared,
                    finalParty
            );

            }finally{net.goui.cosmicdungeon.dungeon.DungeonStartupTiming.record(
                    net.goui.cosmicdungeon.dungeon.DungeonStartupTiming.Phase.RUN_REGISTRATION,registrationStart,finalParty.size());}
            if (err != null) {
                rollbackRegistered(server, ordered);
                Component msg = Component.literal(err).withStyle(ChatFormatting.RED);
                for (ServerPlayer p : finalParty) {
                    p.sendSystemMessage(msg);
                }
                return false;
            }

            long mercenaryStart=net.goui.cosmicdungeon.dungeon.DungeonStartupTiming.start();
            int mercenaryAttempts=0;
            try{
            if(!net.goui.cosmicdungeon.mercenary.MercenaryEntry.reserve(server,prepared.runId(),hires)){
                DungeonLifecycleService.abortActiveRunForPlayer(finalParty.getFirst());return false;
            }
            for(var hire:hires){
                mercenaryAttempts++;
                var target=teleportTargets.get(hire.slot()-1);
                if(target.level()!=dungeonLevel||!net.goui.cosmicdungeon.mercenary.MercenaryEntry.spawn(
                        dungeonLevel,prepared.runId(),hire,target.destinationPos(),success.starterChests())){
                    finalParty.forEach(player->player.sendSystemMessage(Component.literal("Mercenary starter chest or spawn unavailable; entry cancelled.")));
                    DungeonLifecycleService.abortActiveRunForPlayer(finalParty.getFirst());return false;
                }
            }
            }finally{net.goui.cosmicdungeon.dungeon.DungeonStartupTiming.record(
                    net.goui.cosmicdungeon.dungeon.DungeonStartupTiming.Phase.MERCENARY_ADMISSION,mercenaryStart,mercenaryAttempts);}
            long teleportStart=net.goui.cosmicdungeon.dungeon.DungeonStartupTiming.start();
            int teleportAttempts=0;
            try{
            for (int slotIndex = 0; slotIndex < finalParty.size(); slotIndex++) {
                teleportAttempts++;
                ServerPlayer p = finalParty.get(slotIndex);
                TeleportTarget tp = teleportTargets.get(slotIndex);
                if (!p.connection.isAcceptingMessages() || !p.isAlive() || tp == null || tp.level() == null || tp.destinationPos() == null) {
                    p.sendSystemMessage(Component.literal("Teleport target missing for your slot.").withStyle(ChatFormatting.RED));
                    DungeonLifecycleService.abortActiveRunForPlayer(finalParty.getFirst());
                    return false;
                }

                // Authored destination is authoritative, including an obstructed feet position.
                BlockPos destination = tp.destinationPos();
                boolean ok = p.teleportTo(
                        tp.level(),
                        destination.getX() + 0.5D,
                        destination.getY(),
                        destination.getZ() + 0.5D,
                        Set.of(),
                        p.getYRot(),
                        p.getXRot(),
                        true
                );

                if (!ok) {
                    p.sendSystemMessage(Component.literal("Teleport failed for your slot.").withStyle(ChatFormatting.RED));
                    DungeonLifecycleService.abortActiveRunForPlayer(finalParty.getFirst());
                    return false;
                }

                net.goui.cosmicdungeon.dungeon.ChopOwnershipService.clearForDungeonEntry(p);
                DungeonLifecycleService.setPlayerRespawnTo(p, tp.level(), destination, p.getYRot(), p.getXRot());
            }

            }finally{net.goui.cosmicdungeon.dungeon.DungeonStartupTiming.record(
                    net.goui.cosmicdungeon.dungeon.DungeonStartupTiming.Phase.TELEPORT,teleportStart,teleportAttempts);}
            var run = net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData.get(server)
                    .findRunForPlayer(finalParty.getFirst().getUUID()).orElseThrow();
            if (!DungeonLifecycleService.completeStartup(server, run.runId())) {
                DungeonLifecycleService.abortActiveRunForPlayer(finalParty.getFirst());
                return false;
            }
            finalParty.forEach(net.goui.cosmicdungeon.dungeon.DungeonForfeitService::notifyEntry);
            startupTiming.success();
            return true;
        } finally {
            // A failed paste or changed roster owns no inventory; retire its unused copy immediately.
            // Once registered, the durable run and existing handoff recovery own cleanup instead.
            net.goui.cosmicdungeon.dungeon.DungeonInstanceWorlds.get(server).discardPreparation(prepared.runId());
        }
        }
    }

    // TODO(M102): licensed TEST failure-injection at snapshot refresh, each paste, run registration
    // and each teleport/player save, including failures before/after the final startup receipt.
    // Tamsin 1-FcHP73pFytPfoM2KhUPa6tt_2licsgWmWokto4YzE4 (2026-08-19) requires one locked
    // roster. Its full pre-entry inventories remain saved until every owner entered. On restart an
    // incomplete marker rolls back the entire roster. Pre-registration paste failures change no
    // inventory; its unused physical worlds are retired, and their IDs are never reused. Actual authored 36-room bindings remain M81.
}
