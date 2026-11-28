package net.goui.cosmicdungeon.mercenary;

import net.goui.cosmicdungeon.dungeon.*;
import net.goui.cosmicdungeon.dungeon.d1.D1Members;
import net.goui.cosmicdungeon.network.PartyPayloads;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

/** Resume the same retained entity. Never manufacture a replacement for an absent UUID. */
public final class MercenaryRespawns {
    private MercenaryRespawns(){}
    private static int nextPlayer;
    public static void remember(MercenaryEntity entity){
        if(!(entity.level() instanceof ServerLevel level)||entity.rest()==null)return;
        var data=DungeonRunRegistryData.get(level.getServer());
        var run=data.getRun(entity.runId()).orElse(null);
        if(MercenaryLifecycle.admitted(run,entity.contract(),entity.getUUID(),level.dimension().location().toString()))
            data.mercenaryRest(entity.runId(),entity.getUUID(),entity.rest());
    }
    public static void tick(MinecraftServer server){
        var players=server.getPlayerList().getPlayers();
        if(players.isEmpty())return;
        int start=Math.floorMod(nextPlayer,players.size()),count=Math.min(30,players.size());
        nextPlayer=(start+count)%players.size();
        for(int offset=0;offset<count;offset++){
            var player=players.get((start+offset)%players.size());
            var run=D1Members.run(player.level()).orElse(null);
            if(run==null||!D1Members.inside(player,run))continue;
            if (leaving(server, run, player)) continue;
            for (var contract : run.mercenaries()) {
                if (!contract.hirer().equals(player.getUUID())) continue;
                var rest = run.mercenaryRests().get(contract.id());
                if (rest != null && (rest.due(server.overworld().getGameTime())
                        || MercenaryRevival.paid(server, run.runId(), contract.id(), rest))) {
                    recover(server, run, contract, player, rest, false);
                }
            }
        }
    }

    private static boolean leaving(MinecraftServer server, DungeonRunRegistryData.RunRecord run, ServerPlayer player) {
        var recovery = PendingDungeonRecoveryData.get(server);
        var handoff = recovery.handoff(player.getUUID());
        return recovery.completed(player.getUUID()) >= run.runId()
                || handoff != null && handoff.run() == run.runId() && handoff.kind().equals("cleanup");
    }

    /** Only the resting contracts are examined on a tick. Remember a crossing until the original entity loads. */
    public static void reviveAtPads(MinecraftServer server, DungeonRunRegistryData.RunRecord run) {
        if (run.mercenaryRests().isEmpty() || !run.dungeonId().equals("dungeon_1")) return;
        var objectives = net.goui.cosmicdungeon.dungeon.d1.D1RunData.get(server);
        if (objectives.sealed(run.runId())) return;
        for (var contract : run.mercenaries()) {
            var rest = run.mercenaryRests().get(contract.id());
            if (rest == null) continue;
            var hirer = server.getPlayerList().getPlayer(contract.hirer());
            if (hirer == null || !D1Members.inside(hirer, run) || leaving(server, run, hirer)) continue;
            String key = "pad_revival:" + contract.id();
            String death = rest.death() + "/" + rest.until();
            if (!objectives.values(run.runId(), key).contains(death)) {
                if (!net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads.nearOwnPad(hirer, run)) continue;
                objectives.setValue(run.runId(), key, death);
            }
            recover(server, run, contract, hirer, rest, true);
        }
    }

    private static void recover(MinecraftServer server, DungeonRunRegistryData.RunRecord run,
                                MercenaryContract contract, ServerPlayer player, MercenaryRest rest, boolean padRevival) {
        var origin = net.goui.cosmicdungeon.block.custom.ClassSelectorTeleportUtil.resolveLevel(server, rest.dimension());
        if (origin == null || !run.containsDimension(origin.dimension()) || (!padRevival && origin != player.level())) return;
        var entity = origin.getEntity(contract.id());
        if (entity == null) {
            var chunk = new ChunkPos(BlockPos.of(rest.position()));
            if (!origin.areEntitiesLoaded(chunk.toLong()))
                net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrRecovery.ready(server, contract.id(), origin, rest.position());
            return;
        }
        if (!(entity instanceof MercenaryEntity mercenary) || mercenary.runId() != run.runId()
                || !contract.equals(mercenary.contract())) return;
        // Native and locator saves may finish in either order. The retained entity is authoritative.
        if (!mercenary.dormant()) {
            DungeonRunRegistryData.get(server).mercenaryRest(run.runId(), contract.id(), null);
            return;
        }
        if (!rest.equals(mercenary.rest())) {
            remember(mercenary);
            return;
        }
        if (origin == player.level()) {
            if (!MercenaryBrain.teleport(mercenary, player, origin) && !padRevival) return;
        } else {
            var target = player.level();
            var safe = net.goui.cosmicdungeon.rift.SafeTeleportUtil.findLoadedSafeTeleportPos(target, player.blockPosition());
            if (safe == null) return;
            var transition = new net.minecraft.world.level.portal.TeleportTransition(target,
                    net.minecraft.world.phys.Vec3.atBottomCenterOf(safe), net.minecraft.world.phys.Vec3.ZERO,
                    mercenary.getYRot(), mercenary.getXRot(), net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);
            if (!(mercenary.teleport(transition) instanceof MercenaryEntity arrived)) return;
            mercenary = arrived;
        }
        mercenary.resumeAfterRest();
        DungeonRunRegistryData.get(server).mercenaryRest(run.runId(), contract.id(), null);
    }
    public static PartyPayloads.Mercenary status(MinecraftServer server,DungeonRunRegistryData.RunRecord run,
                                                MercenaryContract contract,String owner,java.util.UUID viewer){
        String name=contract.name();
        var skills=MercenarySkills.snapshot(server,run.runId(),contract);
        var resurrection=MercenaryResurrection.snapshot(server,run,contract,viewer);
        var rest=run.mercenaryRests().get(contract.id());
        for(String dimension:run.dungeonDimensionIds()){
            var level=net.goui.cosmicdungeon.block.custom.ClassSelectorTeleportUtil.resolveLevel(server,dimension);
            if(level==null)continue;
            if(level.getEntity(contract.id()) instanceof MercenaryEntity entity&&run.runId()==entity.runId()
                    &&contract.equals(entity.contract())){
                if(entity.rest()!=null)rest=entity.rest();
                else if(entity.isAlive()){
                    var vitals=net.goui.cosmicdungeon.npc.tamsin.PartyVitalsSnapshot.capture(entity,true);
                    return new PartyPayloads.Mercenary(name,owner,vitals.health(),vitals.maxHealth(),-1,"ACTIVE",PartyPayloads.Recovery.NONE,skills,resurrection,contract.classId(),vitals);
                }
                break;
            }
        }
        if(rest==null)return new PartyPayloads.Mercenary(name,owner,0,0,-1,"UNLOADED",PartyPayloads.Recovery.NONE,skills,resurrection,contract.classId(),
                net.goui.cosmicdungeon.network.PartyVitals.UNLOADED.withSkills(net.goui.cosmicdungeon.npc.tamsin.PartySkillsSnapshot.mercenary(server,run.runId(),contract),server.overworld().getGameTime()));
        boolean paid=MercenaryRevival.paid(server,run.runId(),contract.id(),rest);
        var controls=new PartyPayloads.Recovery(net.goui.cosmicdungeon.economy.MercenaryRevivePayment.id(run.runId(),contract.id(),rest.death(),rest.until()).toString(),rest.until(),MercenaryRevival.price(contract),
                viewer.equals(contract.hirer())&&!paid&&!rest.due(server.overworld().getGameTime()));
        return new PartyPayloads.Mercenary(name,owner,0,0,paid?0:rest.seconds(server.overworld().getGameTime()),"RESPAWNING",controls,skills,resurrection,contract.classId(),
                net.goui.cosmicdungeon.network.PartyVitals.DEAD.withSkills(net.goui.cosmicdungeon.npc.tamsin.PartySkillsSnapshot.mercenary(server,run.runId(),contract),server.overworld().getGameTime()));
    }
}
