package net.goui.cosmicdungeon.block.entity;

import net.goui.cosmicdungeon.mixin.BaseSpawnerAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/** Cosmic-only placement policy; native saved data, spawn events and delay selection remain intact. */
final class CosmicSpawnerRuntime {
    private CosmicSpawnerRuntime() {}
    static void tick(ServerLevel level, BlockPos pos, CosmicSpawnerBlockEntity owner,
            BaseSpawner spawner) {
        if (!level.getServer().isSpawnerBlockEnabled()
                || !level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5,
                        pos.getZ() + 0.5, owner.getSpawnerRequiredPlayerRange())) return;
        if (owner.getSpawnerDelayTicks() == -1) delay(owner, spawner, level, pos);
        if (owner.getSpawnerDelayTicks() > 0) {
            var profile = net.goui.cosmicdungeon.dungeon.DungeonDifficultyEvents.profile(level);
            owner.tickSpawnDelay(profile == null ? 1 : profile.spawnDelay());
            return;
        }
        if (!owner.mayRetryPlacement(level.getGameTime())) return;
        if (owner.isBossOneShot() && !SpawnerBossGroups.maySpawn(level, owner)) {
            owner.deferPlacement(level.getGameTime());
            return;
        }
        SpawnData data = owner.currentSpawnData(); // delay(-1) may select a new weighted potential.
        if (!CosmicSpawnerAwareness.allowedBySight(level, pos, owner.getSpawnerRequiredPlayerRange(), data.getEntityToSpawn())) {
            owner.deferPlacement(level.getGameTime());
            return;
        }
        boolean spawned = false;
        for (int i = 0; i < owner.getSpawnerSpawnCount(); i++) {
            // Ignore authored absolute Pos only for this attempt; never rewrite the saved NBT.
            var tag = data.getEntityToSpawn().copy();
            tag.remove("Pos");
            Entity entity = EntityType.loadEntityRecursive(tag, level, EntitySpawnReason.SPAWNER,
                    part -> {
                        part.snapTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                                level.random.nextFloat() * 360.0F, 0);
                        return part;
                    });
            if (entity == null) { delay(owner, spawner, level, pos); return; }
            if (!entity.getType().getCategory().isFriendly() && level.getDifficulty() == Difficulty.PEACEFUL) return;
            if (entity instanceof Mob mob) {
                boolean basic = tag.size() == 1 && tag.getString("id").isPresent();
                EventHooks.finalizeMobSpawnSpawner(mob, level, level.getCurrentDifficultyAt(pos),
                        EntitySpawnReason.SPAWNER, null, spawner, basic);
                data.getEquipment().ifPresent(mob::equip);
            }
            // Apply actual size/equipment before testing the complete entity/passenger bounds.
            if (!entity.getSelfAndPassengers().allMatch(part ->
                    CosmicSpawnerEntities.assignFresh(part, owner.oneShotSpawnTag(), level))) {
                owner.deferPlacement(level.getGameTime());
                return;
            }
            entity.getSelfAndPassengers().forEach(part -> {
                part.getPersistentData().remove(SpawnerBossGroups.TEST_SOURCE);
                if (part == entity) part.getPersistentData().putBoolean(CosmicSpawnerBlockEntity.SPAWN_ROOT, true);
                else part.getPersistentData().remove(CosmicSpawnerBlockEntity.SPAWN_ROOT);
                CosmicSpawnerSpawnDefaults.applyIfNeeded(part);
                owner.maintainTaggedEntity(part);
                if (!part.getPersistentData().contains(CosmicSpawnerEntityIntrinsicDropData.ROOT_KEY))
                    CosmicSpawnerEntityIntrinsicDropData.write(part, java.util.Map.of());
            });
            SpawnerMobScale.apply(entity, owner.getSpawnerMobScale());
            if (!CosmicSpawnerPlacement.place(level, entity, pos)) {
                owner.setSpawnBlocked(true);
                owner.deferPlacement(level.getGameTime());
                if (spawned) delay(owner, spawner, level, pos);
                return;
            }
            owner.setSpawnBlocked(false);
            if (data.getCustomSpawnRules().isPresent()
                    && !data.getCustomSpawnRules().get().isValidPosition(entity.blockPosition(), level)) continue;
            if (entity instanceof Mob mob) {
                var event = new MobSpawnEvent.PositionCheck(mob, level, EntitySpawnReason.SPAWNER, spawner);
                NeoForge.EVENT_BUS.post(event);
                if (event.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL) continue;
                // DEFAULT intentionally excludes entity collision. Block bounds were checked above.
                if (event.getResult() == MobSpawnEvent.PositionCheck.Result.DEFAULT
                        && data.getCustomSpawnRules().isEmpty()
                        && !mob.checkSpawnRules(level, EntitySpawnReason.SPAWNER)) continue;
            }
            if (!entity.getSelfAndPassengers().allMatch(part -> CosmicSpawnerPlacement.clear(level, part))) continue;
            var members = entity.getSelfAndPassengers().toList();
            boolean boss = owner.isBossOneShot();
            int cost = boss ? 1 : (int) members.stream().filter(Entity::isAlive).count();
            int cap = owner.getSpawnerMobCap();
            if ((!fitsCap(cap, CosmicSpawnerEntities.count(level, owner.oneShotSpawnTag()), cost))
                    || (boss && !SpawnerBossGroups.maySpawn(level, owner))) {
                if (spawned) delay(owner, spawner, level, pos);
                else owner.deferPlacement(level.getGameTime());
                return;
            }
            owner.spawnTraits().applyFresh(level, entity);
            members.forEach(CosmicSpawnerAwareness::fresh);
            if (!level.tryAddFreshEntityWithPassengers(entity)) { delay(owner, spawner, level, pos); return; }
            // The native return value only rules out duplicate UUIDs. Join listeners may veto any member.
            if (members.stream().anyMatch(part -> !part.isAlive() || level.getEntity(part.getUUID()) != part)
                    || (boss && (level.getBlockEntity(pos) != owner || !owner.isBossOneShot()
                            || !SpawnerBossGroups.maySpawn(level, owner)))) {
                for (var part : members) if (level.getEntity(part.getUUID()) == part) part.discard();
                delay(owner, spawner, level, pos);
                return;
            }
            if (boss) owner.bossAdmitted(level, members);
            level.levelEvent(2004, pos, 0);
            level.gameEvent(entity, GameEvent.ENTITY_PLACE, entity.blockPosition());
            if (entity instanceof Mob mob) mob.spawnAnim();
            if (boss) {
                if (!owner.isRemoved()) delay(owner, spawner, level, pos);
                return;
            }
            spawned = true;
        }
        if (spawned) delay(owner, spawner, level, pos);
        else owner.deferPlacement(level.getGameTime());
    }
    static boolean fitsCap(int cap, int existing, int incoming) {
        return (long) existing + incoming <= SpawnerCap.resolve(false, cap);
    }
    private static void delay(CosmicSpawnerBlockEntity owner, BaseSpawner spawner, ServerLevel level, BlockPos pos) {
        var before = owner.currentSpawnData();
        ((BaseSpawnerAccess) spawner).cosmicdungeon$delay(level, pos);
        var after = owner.currentSpawnData();
        if (before == after || after == null || owner.isRemoved()) return;
        var next = after.getEntityToSpawn();
        if (before == null || !java.util.Objects.equals(before.getEntityToSpawn().get("id"), next.get("id"))
                || !java.util.Objects.equals(before.getEntityToSpawn().get("equipment"), next.get("equipment")))
            owner.markUpdated();
    }
}
