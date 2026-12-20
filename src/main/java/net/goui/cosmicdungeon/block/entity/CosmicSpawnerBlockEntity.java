// file: src/main/java/net/goui/cosmicdungeon/block/entity/CosmicSpawnerBlockEntity.java
package net.goui.cosmicdungeon.block.entity;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.Spawner;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

public class CosmicSpawnerBlockEntity extends BlockEntity implements Spawner {
    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Toggle extra spawner debug logging with:
     * -Dcosmicdungeon.debugSpawner=true
     */
    private static final boolean DEBUG = Boolean.getBoolean("cosmicdungeon.debugSpawner");

    public static final String DATA_VERSION_KEY = "CosmicSpawnerDataVersion";
    public static final int CURRENT_DATA_VERSION = 154;
    public static final int LEGACY_1_5_0_DATA_VERSION = 150;

    // Persisted: what this spawner is set to spawn (label + commands + client preview bootstrap)
    private String spawnerEntityId = "none";
    private CosmicSpawnerPreset spawnerPreset;
    private int loadedDataVersion = CURRENT_DATA_VERSION;
    private boolean savedDataVersionPresent=true;
    // Only unsupported records retain an opaque copy. Block identity and attachments belong to Minecraft.
    private static final java.util.Set<String> ENGINE_FIELDS = java.util.Set.of(
            "id", "x", "y", "z", "components", "neoforge:attachments", "NeoForgeData", "keepPacked");
    private String readOnlyField = "";
    private SpawnerNativeExtras nativeExtras;
    public boolean isReadOnly() { return !readOnlyField.isEmpty(); }
    /** An unsupported save cannot prove that this is an ordinary spawner. */
    public boolean isOrdinaryDestructible() { return !isReadOnly() && !isBossOneShot(); }
    String readOnlyField() { return readOnlyField; }
    private CompoundTag unknownFields = new CompoundTag();
    private static final java.util.Set<String> KNOWN_FIELDS = java.util.Set.of(DATA_VERSION_KEY,
            "SpawnerEntityId","SpawnerPreset","BossOneShot","BossHasSpawned","SpawnerMobCap","CosmicSpawnBlocked",
            "Delay","MinSpawnDelay","MaxSpawnDelay","SpawnCount","MaxNearbyEntities","RequiredPlayerRange","SpawnRange",
            "SpawnData","SpawnPotentials","id","x","y","z","components","neoforge:attachments","NeoForgeData");


    // One boss group per block. A successful spawn consumes the block only in an active run.
    // Default: false
    private boolean bossOneShot = false;

    // Persisted: whether the one-shot spawner has already successfully spawned.
    // Default: false
    private boolean bossHasSpawned = false;

    // Persisted: max living mobs that this individual spawner may have active at one time.
    // A value <= 0 means uncapped. Spawned mobs are tracked with this spawner's unique entity tag.
    private int spawnerMobCap = SpawnerCap.MAX;
    private boolean needsCapSave;

    // Client-side spin
    private float renderSpin;
    private float renderSpinPrev;
    private static final float SPIN_DEG_PER_TICK = 2f;

    // Client preview depends on BaseSpawner internal state
    private boolean clientSpawnerDirty = true;
    private final SpawnerPreview preview = new SpawnerPreview();
    public void applyPreviewEquipment(Entity display) { preview.apply(display); }

    // Coalesce server->client block updates (avoid spamming within same tick)
    private long lastUpdateGameTime = Long.MIN_VALUE;

    private boolean spawnBlocked;
    private long nextPlacementAttempt;

    public boolean isSpawnBlocked() { return spawnBlocked; }
    SpawnData currentSpawnData() { return spawner.currentSpawnData; }
    void setSpawnBlocked(boolean blocked) {
        if (spawnBlocked == blocked) return;
        spawnBlocked = blocked;
        markUpdated();
    }
    boolean mayRetryPlacement(long now) { return now >= nextPlacementAttempt; }
    void deferPlacement(long now) { nextPlacementAttempt = now + 10; }
    private final net.goui.cosmicdungeon.dungeon.DungeonDifficulty.Clock difficultyClock =
            new net.goui.cosmicdungeon.dungeon.DungeonDifficulty.Clock();
    void tickSpawnDelay(double multiplier) {
        setIntRaw(F_SPAWN_DELAY, Math.max(0, getSpawnerDelayTicks() - difficultyClock.step(multiplier)));
    }

    /**
     * Stable marker prefix added to every mob emitted by a Cosmic Mob Spawner.
     * Keep this storage-free: existing 1.5.0 block entities upgrade at runtime by
     * rewriting only the pending SpawnData before the next spawn.
     */
    public static final String COSMIC_SPAWNER_TAG_PREFIX = "cosmic_spawner_";

    // -------- Reflection access to BaseSpawner private config fields --------
    // These are mapping-sensitive. We treat missing fields as "feature disabled" instead of hard-crashing.
    private static final @Nullable Field F_SPAWN_DELAY;
    private static final @Nullable Field F_MIN_SPAWN_DELAY;
    private static final @Nullable Field F_MAX_SPAWN_DELAY;
    private static final @Nullable Field F_SPAWN_COUNT;
    private static final @Nullable Field F_SPAWN_RANGE;
    private static final @Nullable Field F_MAX_NEARBY_ENTITIES;
    private static final @Nullable Field F_REQUIRED_PLAYER_RANGE;

    /**
     * BaseSpawner caches a "display" entity instance for the spinning mob preview.
     * If this cache isn't invalidated when the mob is changed, the spawner can keep rendering the OLD mob.
     */
    private static final @Nullable Field F_DISPLAY_ENTITY;

    static {
        // Mojang name set (commonly stable), but can change with mappings.
        F_SPAWN_DELAY = reflectField(BaseSpawner.class, "spawnDelay");
        F_MIN_SPAWN_DELAY = reflectField(BaseSpawner.class, "minSpawnDelay");
        F_MAX_SPAWN_DELAY = reflectField(BaseSpawner.class, "maxSpawnDelay");
        F_SPAWN_COUNT = reflectField(BaseSpawner.class, "spawnCount");
        F_SPAWN_RANGE = reflectField(BaseSpawner.class, "spawnRange");
        F_MAX_NEARBY_ENTITIES = reflectField(BaseSpawner.class, "maxNearbyEntities");
        F_REQUIRED_PLAYER_RANGE = reflectField(BaseSpawner.class, "requiredPlayerRange");

        // Mojang name is typically "displayEntity" but we fall back to a type scan to be resilient.
        F_DISPLAY_ENTITY = findDisplayEntityField();

        // Warn (once) if any knob fields are missing, but do NOT crash.
        if (F_SPAWN_DELAY == null
                || F_MIN_SPAWN_DELAY == null
                || F_MAX_SPAWN_DELAY == null
                || F_SPAWN_COUNT == null
                || F_SPAWN_RANGE == null
                || F_MAX_NEARBY_ENTITIES == null
                || F_REQUIRED_PLAYER_RANGE == null) {
            LOGGER.warn("CosmicSpawner: One or more BaseSpawner config fields could not be reflected. " +
                    "Spawner knob commands (delay/range/count/players/cap) may be limited on this mapping.");
        }
    }

    @Nullable
    private static Field reflectField(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * Forces the BaseSpawner to rebuild its client-side preview entity.
     * Best-effort: if mappings differ, we just skip without crashing.
     */
    private void invalidatePreviewEntityCache() {
        if (F_DISPLAY_ENTITY == null) return;
        try {
            if (F_DISPLAY_ENTITY.getType() == Optional.class) {
                F_DISPLAY_ENTITY.set(this.spawner, Optional.empty());
            } else {
                F_DISPLAY_ENTITY.set(this.spawner, null);
            }
        } catch (Throwable t) {
            // No crash; preview may just not refresh on some mappings.
            if (DEBUG) LOGGER.debug("Failed to invalidate BaseSpawner preview entity cache", t);
        }
    }

    @Nullable
    private static Field findDisplayEntityField() {
        // Preferred name
        try {
            Field f = BaseSpawner.class.getDeclaredField("displayEntity");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException ignored) {
            // fall through
        }

        // Fallback: find the first field that can hold an Entity reference (or Optional cache).
        for (Field f : BaseSpawner.class.getDeclaredFields()) {
            Class<?> t = f.getType();
            if (Entity.class.isAssignableFrom(t) || t == Optional.class) {
                try {
                    f.setAccessible(true);
                    return f;
                } catch (Throwable ignored) {
                    // ignore
                }
            }
        }
        return null;
    }

    private final CosmicBaseSpawner spawner = new CosmicBaseSpawner();

    private final class CosmicBaseSpawner extends BaseSpawner {
        @Override public com.mojang.datafixers.util.Either<BlockEntity, Entity> getOwner() {
            return com.mojang.datafixers.util.Either.left(CosmicSpawnerBlockEntity.this);
        }
        private SpawnData currentSpawnData;
        private boolean warnedMalformedTags;
        @Override
        public void broadcastEvent(Level level, BlockPos pos, int id) {
            level.blockEvent(pos, CosmicSpawnerBlockEntity.this.getBlockState().getBlock(), id, 0);
        }

        @Override
        protected void setNextSpawnData(@Nullable Level level, BlockPos pos, SpawnData nextSpawnData) {
            // Decorate each selected potential without discarding authored NBT or equipment.
            currentSpawnData = selectedSpawnData(nextSpawnData);
            super.setNextSpawnData(level, pos, currentSpawnData);
            boolean malformed = !CosmicSpawnDataRules.canTag(currentSpawnData.getEntityToSpawn());
            if (malformed && !warnedMalformedTags)
                LOGGER.warn("CosmicSpawner at {} has malformed authored Tags; preserve data and pause spawning for developer review", pos);
            warnedMalformedTags = malformed;
        }
        public void setNextSpawnDataPublic(@Nullable Level level, BlockPos pos, SpawnData nextSpawnData) {
            this.setNextSpawnData(level, pos, nextSpawnData);
        }
    }

    public CosmicSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COSMIC_SPAWNER.get(), pos, state);
    }

    /** Exact detached representation used for each native weighted selection and editor conflict comparison. */
    public SpawnData selectedSpawnData(SpawnData source) {
        var tagged = CosmicSpawnDataRules.tagged(source.getEntityToSpawn(), oneShotSpawnTag(), configuredSpawnEntity());
        return forceFullBrightRules(new SpawnData(tagged, source.getCustomSpawnRules(), source.getEquipment()));
    }

    public BaseSpawner getSpawner() {
        return this.spawner;
    }

    public float getRenderSpinDegrees(float partialTick) {
        return Mth.lerp(partialTick, this.renderSpinPrev, this.renderSpin);
    }

    public String getSpawnerEntityId() {
        return spawnerEntityId;
    }

    public String getSpawnerDisplayEntityId() {
        return this.spawnerPreset != null && !this.spawnerPreset.isFutureVersion() ? this.spawnerPreset.getDisplayEntityTypeId().toString() : spawnerEntityId;
    }

    public @Nullable net.minecraft.network.chat.Component effectiveMobName() {
        var data = spawner.currentSpawnData;
        return CosmicSpawnerPreset.effectiveName(spawnerPreset, data == null ? new CompoundTag() : data.getEntityToSpawn());
    }

    public String getSpawnerDisplayMobName() {
        var name = effectiveMobName();
        return name == null || name.getString().isBlank() ? "unnamed" : name.getString();
    }

    public void setSpawnerEntityId(String id) {
        this.spawnerEntityId = (id == null || id.isBlank()) ? "none" : id.trim();
        if (this.spawner.currentSpawnData != null && !"none".equals(this.spawnerEntityId))
            this.spawner.currentSpawnData.getEntityToSpawn().putString("id", this.spawnerEntityId);
        this.clientSpawnerDirty = true;
        invalidatePreviewEntityCache();
        this.setChanged();
    }

    // ----------------------------
    // Boss one-shot API (command + debug)
    // ----------------------------

    public boolean isBossOneShot() {
        return bossOneShot;
    }

    public boolean hasBossSpawned() {
        return bossHasSpawned;
    }

    public SpawnerTraits spawnTraits() { return SpawnerTraits.read(unknownFields); }

    public double getSpawnerMobScale() {
        // Raw optional data stays in the lossless passthrough map, including on old chunk saves.
        return SpawnerMobScale.read(unknownFields);
    }

    public int getSpawnerMobCap() {
        return spawnerMobCap;
    }

    public void setSpawnerMobCap(int cap) {
        this.spawnerMobCap = SpawnerCap.resolve(bossOneShot, cap);
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            markUpdated();
        }
    }

    /**
     * Enables/disables one-shot self-destruct behavior.
     * Enabling also rearms the spawner (BossHasSpawned=false).
     */
    public void setBossOneShot(boolean enabled) {
        this.bossOneShot = enabled;
        if (enabled) {
            // Rearm on enable so you can turn it on after setting mob/delay.
            this.bossHasSpawned = false;
            this.spawnerMobCap = 1;
        }
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            markUpdated();
        }
    }

    /** Call after changing config on the server to push a BE update to clients. */
    public void markUpdated() {
        if (this.level == null) return;

        // Only meaningful server-side; client calling this is a no-op.
        if (this.level.isClientSide()) return;

        long now = this.level.getGameTime();
        if (now == this.lastUpdateGameTime) return; // coalesce within same tick
        this.lastUpdateGameTime = now;

        BlockState st = this.getBlockState();
        this.level.sendBlockUpdated(this.worldPosition, st, st, 3);

        if (DEBUG) {
            LOGGER.debug("CosmicSpawner BE update sent @ {}", this.worldPosition);
        }
    }

    @Override
    public void setEntityId(EntityType<?> type, RandomSource random) {
        Level level = this.level;
        if (level != null) {
            this.spawner.setEntityId(type, level, random, this.worldPosition);
            this.spawnerEntityId = String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(type));
            this.clientSpawnerDirty = true;
            invalidatePreviewEntityCache();

            // If boss one-shot is enabled, changing entity should rearm it.
            if (this.bossOneShot) {
                this.bossHasSpawned = false;
            }

            this.setChanged();
            if (!level.isClientSide()) markUpdated();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();

        // Client: rebuild preview spawner state (rendered mob) whenever we load or receive updates.
        if (this.level != null && this.level.isClientSide()) {
            this.clientSpawnerDirty = true;
            ensureClientPreviewConfigured();
            return;
        }

        // Native load already restored weighted/current SpawnData. Reapplying an entity ID here
        // would erase authored fields. Naturally loaded old chunks migrate only in the main world.
        SpawnerDevelopmentMigration.loaded(this);
    }

    public boolean needsDevelopmentUpgrade(){
        return !isReadOnly() && (needsCapSave || loadedDataVersion<CURRENT_DATA_VERSION
                ||spawnerPreset!=null&&spawnerPreset.needsDevelopmentUpgrade());
    }
    void upgradeDevelopmentData(){
        if(!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)
                ||!SpawnerDevelopmentMigration.developmentWorld(serverLevel))return;
        if (!needsDevelopmentUpgrade()) return;
        // Commit the outer version only after the embedded conversion completes.
        if (spawnerPreset != null) spawnerPreset.upgradeDevelopmentData();
        loadedDataVersion = CURRENT_DATA_VERSION;
        savedDataVersionPresent = true;
        needsCapSave = false;
        setChanged(); // Persist with the main world's normal save; never publishes a dungeon snapshot.
    }

    // ----------------------------
    // Runtime config setters (server-side)
    // ----------------------------

    public void setSpawnerDelayTicks(int ticks) {
        setInt(F_SPAWN_DELAY, ticks);
    }

    public void setSpawnerDelayRange(int minTicks, int maxTicks) {
        if (maxTicks < minTicks) {
            int tmp = minTicks;
            minTicks = maxTicks;
            maxTicks = tmp;
        }
        setInt(F_MIN_SPAWN_DELAY, minTicks);
        setInt(F_MAX_SPAWN_DELAY, maxTicks);
    }

    public void setSpawnerSpawnRange(int rangeBlocks) {
        setInt(F_SPAWN_RANGE, rangeBlocks);
    }

    public void setSpawnerSpawnCount(int count) {
        setInt(F_SPAWN_COUNT, count);
    }

    /**
     * Temporarily adjusts BaseSpawner spawnCount for server-side runtime limiting only.
     * This intentionally avoids setChanged()/markUpdated() so clients and saved data keep
     * seeing the configured designer value rather than a transient per-tick cap.
     */
    private void setSpawnerSpawnCountTransient(int count) {
        setIntRaw(F_SPAWN_COUNT, count);
    }

    /** requiredPlayerRange */
    public void setSpawnerRequiredPlayerRange(int blocks) {
        setInt(F_REQUIRED_PLAYER_RANGE, blocks);
    }

    /** maxNearbyEntities */
    public void setSpawnerMaxNearbyEntities(int cap) {
        setInt(F_MAX_NEARBY_ENTITIES, cap);
    }

    private void setInt(@Nullable Field f, int value) {
        if (f == null) {
            if (DEBUG) LOGGER.debug("CosmicSpawner: config field missing; cannot set value {}", value);
            return;
        }
        try {
            f.setInt(this.spawner, value);
        } catch (Throwable t) {
            LOGGER.warn("CosmicSpawner: failed to set spawner field {}", f.getName(), t);
            return;
        }
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) markUpdated();
    }

    // ----------------------------
    // Runtime config getters (for /spawner stats)
    // ----------------------------

    public int getSpawnerDelayTicks() { return getInt(F_SPAWN_DELAY, 0); }
    public int getSpawnerMinSpawnDelay() { return getInt(F_MIN_SPAWN_DELAY, 0); }
    public int getSpawnerMaxSpawnDelay() { return getInt(F_MAX_SPAWN_DELAY, 0); }
    public int getSpawnerSpawnCount() { return getInt(F_SPAWN_COUNT, 0); }
    public int getSpawnerSpawnRange() { return getInt(F_SPAWN_RANGE, 0); }
    public int getSpawnerMaxNearbyEntities() { return getInt(F_MAX_NEARBY_ENTITIES, 0); }
    public int getSpawnerRequiredPlayerRange() { return getInt(F_REQUIRED_PLAYER_RANGE, 0); }

    private int getInt(@Nullable Field f, int fallback) {
        if (f == null) return fallback;
        try {
            return f.getInt(this.spawner);
        } catch (Throwable t) {
            return fallback;
        }
    }

    // ----------------------------
    // Saving / Loading (Value I/O)
    // ----------------------------

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);

        // Transient client status is absent in durable world saves.
        this.spawnBlocked = input.getBooleanOr("CosmicSpawnBlocked", false);
        this.nextPlacementAttempt = 0;
        int dataVersion = input.getIntOr(DATA_VERSION_KEY, LEGACY_1_5_0_DATA_VERSION);
        this.loadedDataVersion = dataVersion;
        var stored = SpawnerTagFields.unknown(input, ENGINE_FIELDS);
        readOnlyField = SpawnerSaveShape.problem(stored);
        nativeExtras = isReadOnly() ? null : SpawnerNativeExtras.capture(stored, input.lookup());
        if (!isReadOnly()) KNOWN_FIELDS.forEach(stored::remove);
        this.unknownFields = stored;
        this.spawnerPreset = null;
        this.savedDataVersionPresent=input.getInt(DATA_VERSION_KEY).isPresent();

        this.spawnerEntityId = input.getString("SpawnerEntityId").orElse("none");

        if (isReadOnly()) {
            // Keep the existing opaque preset API available to inspectors. Never interpret a malformed one.
            if (stored.getCompoundOrEmpty("SpawnerPreset").getIntOr("presetVersion", 0) > CosmicSpawnerPreset.PRESET_VERSION)
                input.child("SpawnerPreset").ifPresent(child -> this.spawnerPreset = CosmicSpawnerPreset.load(child));
            this.bossOneShot = this.bossHasSpawned = false;
            this.spawnerMobCap = SpawnerCap.MAX;
            return;
        }
        input.child("SpawnerPreset").ifPresent(child -> this.spawnerPreset=CosmicSpawnerPreset.load(child,
                input.child("SpawnData").flatMap(data -> data.child("entity")).flatMap(entity -> entity.read("equipment", CompoundTag.CODEC))
                        .orElseGet(CompoundTag::new)));

        // Boss one-shot persisted flags
        this.bossOneShot = input.getBooleanOr("BossOneShot", false);
        this.bossHasSpawned = input.getBooleanOr("BossHasSpawned", false);
        int storedCap = input.getIntOr("SpawnerMobCap", 0);
        this.spawnerMobCap = SpawnerCap.resolve(bossOneShot, storedCap);
        needsCapSave = storedCap != spawnerMobCap;
        this.clientSpawnerDirty = true;

        // Native load restores SpawnData and weighted SpawnPotentials, previously omitted here.
        // Seed old saves lacking these optional fields; keep the existing numeric compatibility reads.
        this.spawner.setNextSpawnDataPublic(this.level, this.worldPosition,
                new SpawnData(CosmicSpawnDataRules.tagged(new CompoundTag(), oneShotSpawnTag(),
                        configuredSpawnEntity()), Optional.empty(), Optional.empty()));
        this.spawner.load(this.level, this.worldPosition, input);
        restoreSpawnerFieldsFromSavedNbt(input);
    }

    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);

        SpawnerTagFields.write(unknownFields,output);
        if (isReadOnly()) return;
        if(savedDataVersionPresent)output.putInt(DATA_VERSION_KEY,loadedDataVersion);
        output.putString("SpawnerEntityId", this.spawnerEntityId);
        if (this.spawnerPreset != null) {
            this.spawnerPreset.save(output.child("SpawnerPreset"));
        }

        // Boss one-shot persisted flags
        output.putBoolean("BossOneShot", this.bossOneShot);
        output.putBoolean("BossHasSpawned", this.bossHasSpawned);
        output.putInt("SpawnerMobCap", this.spawnerMobCap);

        // Vanilla/BaseSpawner persisted fields (Delay/MinSpawnDelay/MaxSpawnDelay/SpawnCount/etc + SpawnData)
        if (nativeExtras == null) this.spawner.save(output);
        else nativeExtras.save(this.spawner, output);
    }

    private void restoreSpawnerFieldsFromSavedNbt(net.minecraft.world.level.storage.ValueInput input) {
        // If keys are missing, keep whatever the spawner currently has (vanilla defaults).
        setIntRaw(F_SPAWN_DELAY, input.getInt("Delay").orElse(getIntRaw(F_SPAWN_DELAY)));
        setIntRaw(F_MIN_SPAWN_DELAY, input.getInt("MinSpawnDelay").orElse(getIntRaw(F_MIN_SPAWN_DELAY)));
        setIntRaw(F_MAX_SPAWN_DELAY, input.getInt("MaxSpawnDelay").orElse(getIntRaw(F_MAX_SPAWN_DELAY)));
        setIntRaw(F_SPAWN_COUNT, input.getInt("SpawnCount").orElse(getIntRaw(F_SPAWN_COUNT)));
        setIntRaw(F_MAX_NEARBY_ENTITIES, input.getInt("MaxNearbyEntities").orElse(getIntRaw(F_MAX_NEARBY_ENTITIES)));
        setIntRaw(F_REQUIRED_PLAYER_RANGE, input.getInt("RequiredPlayerRange").orElse(getIntRaw(F_REQUIRED_PLAYER_RANGE)));
        setIntRaw(F_SPAWN_RANGE, input.getInt("SpawnRange").orElse(getIntRaw(F_SPAWN_RANGE)));
    }

    private int getIntRaw(@Nullable Field field) {
        if (field == null) return 0;
        try {
            return (int) field.get(this.spawner);
        } catch (Throwable t) {
            if (DEBUG) LOGGER.debug("Failed to read spawner field {}", field.getName(), t);
            return 0;
        }
    }

    /** Sets a BaseSpawner int field without marking the chunk dirty (used only while loading). */
    private void setIntRaw(@Nullable Field field, int value) {
        if (field == null) return;
        try {
            field.setInt(this.spawner, value);
        } catch (Throwable t) {
            if (DEBUG) LOGGER.debug("Failed to set spawner field {}", field.getName(), t);
        }
    }

    // ----------------------------
    // Server -> client sync
    // ----------------------------

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        // Public chunk/block updates carry visual identity only. Detailed configuration is Developer-only.
        var tag = new CompoundTag();
        tag.putInt(DATA_VERSION_KEY,CURRENT_DATA_VERSION);
        tag.putString("SpawnerEntityId",spawnerEntityId);
        tag.putBoolean("CosmicSpawnBlocked", spawnBlocked);
        SpawnerPreview.write(this, registries, tag);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(net.minecraft.world.level.storage.ValueInput input) {
        preview.read(input);
        this.loadWithComponents(input);
        this.clientSpawnerDirty = true;
        if (this.level != null && this.level.isClientSide()) {
            ensureClientPreviewConfigured();
        }
    }

    @Override
    public void onDataPacket(Connection net, net.minecraft.world.level.storage.ValueInput valueInput) {
        preview.read(valueInput);
        this.loadWithComponents(valueInput);
        this.clientSpawnerDirty = true;
        if (this.level != null && this.level.isClientSide()) {
            ensureClientPreviewConfigured();
        }
    }

    // ----------------------------
    // Client preview bootstrap
    // ----------------------------

    private void ensureClientPreviewConfigured() {
        if (this.level == null || !this.level.isClientSide()) return;
        if (!this.clientSpawnerDirty) return;

        String id = (this.spawnerEntityId == null) ? "none" : this.spawnerEntityId.trim();
        if (id.isEmpty() || id.equalsIgnoreCase("none")) {
            this.clientSpawnerDirty = false;
            return;
        }

        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            LOGGER.warn("CosmicSpawner at {} has invalid entity id '{}'", this.worldPosition, id);
            this.clientSpawnerDirty = false;
            return;
        }

        var typeOpt = BuiltInRegistries.ENTITY_TYPE.getOptional(rl);
        if (typeOpt.isEmpty()) {
            LOGGER.warn("CosmicSpawner at {} references unknown entity type '{}'", this.worldPosition, rl);
            this.clientSpawnerDirty = false;
            return;
        }

        this.spawner.setEntityId(typeOpt.get(), this.level, this.level.getRandom(), this.worldPosition);
        invalidatePreviewEntityCache();
        this.clientSpawnerDirty = false;
    }

    String oneShotSpawnTag() {
        return COSMIC_SPAWNER_TAG_PREFIX
                + this.worldPosition.getX() + "_"
                + this.worldPosition.getY() + "_"
                + this.worldPosition.getZ();
    }

    private String configuredSpawnEntity() {
        ResourceLocation id = this.spawnerPreset != null && !this.spawnerPreset.isFutureVersion()
                ? this.spawnerPreset.getEntityTypeId() : ResourceLocation.tryParse(this.spawnerEntityId);
        return id == null || "none".equals(this.spawnerEntityId) ? null : id.toString();
    }

    private void applySpawnTagToSpawnerData() {
        // The setter also covers later weighted-potential selections. Do not rebuild per tick.
        if (this.spawner.currentSpawnData != null) return;
        CompoundTag entity = CosmicSpawnDataRules.tagged(new CompoundTag(),
                oneShotSpawnTag(), configuredSpawnEntity());
        this.spawner.setNextSpawnDataPublic(this.level, this.worldPosition,
                new SpawnData(entity, Optional.empty(), Optional.empty()));
        invalidatePreviewEntityCache();
    }

    private int countTaggedEntities(net.minecraft.server.level.ServerLevel sl) {
        return CosmicSpawnerEntities.count(sl, oneShotSpawnTag());
    }

    static final String SPAWN_ROOT = "cosmicdungeon:spawn_root";

    void maintainTaggedEntity(Entity entity) {
        if (isReadOnly() || "none".equals(spawnerEntityId) || (bossOneShot && bossHasSpawned)
                || !entity.isAlive() || !oneShotSpawnTag().equals(CosmicSpawnerEntities.soleOwner(entity))) return;
        CosmicSpawnerSpawnDefaults.applyIfNeeded(entity);
        if (spawnerPreset != null && BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(spawnerPreset.getEntityTypeId()))
            spawnerPreset.applyToEntity(entity);
        else if (spawnerPreset != null) {
            spawnerPreset.applyLoot(entity);
            spawnerPreset.applyWeightedEquipment(entity, entity.getPersistentData().getBooleanOr(SPAWN_ROOT, false));
        }
    }
    // ----------------------------
    // Tick hooks
    // ----------------------------

    public static void clientTick(Level level, BlockPos pos, BlockState state, CosmicSpawnerBlockEntity be) {
        be.ensureClientPreviewConfigured();
        be.spawner.clientTick(level, pos);

        be.renderSpinPrev = be.renderSpin;
        be.renderSpin += SPIN_DEG_PER_TICK;
        if (be.renderSpin >= 360.0f) be.renderSpin -= 360.0f;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CosmicSpawnerBlockEntity be) {
        if (be.isReadOnly() || "none".equals(be.spawnerEntityId)) return;

        if (!(level instanceof net.minecraft.server.level.ServerLevel sl)) return;

        // Boss one-shot: if already spawned once, do nothing (prevents repeat spawns on reload edge cases).
        if (be.bossOneShot && be.bossHasSpawned) {
            return;
        }

        // Tag every Cosmic Spawner mob, including legacy/base-entity-only spawners with no preset, cap, or boss flag.
        // Saved SpawnData/potentials and preset fields remain authoritative.
        be.applySpawnTagToSpawnerData();
        if (!CosmicSpawnDataRules.canTag(be.spawner.currentSpawnData.getEntityToSpawn())) return;

        CosmicSpawnerEntities.request(be, sl, be.oneShotSpawnTag());
        int before = be.countTaggedEntities(sl);
        if (before >= be.spawnerMobCap) {
            return;
        }

        int originalSpawnCount = be.getSpawnerSpawnCount();
        boolean limitedSpawnCount = false;
        var difficulty = net.goui.cosmicdungeon.dungeon.DungeonDifficultyEvents.profile(sl);
        int spawnLimit = difficulty == null ? originalSpawnCount : difficulty.count(originalSpawnCount, be.bossOneShot);
        if (be.bossOneShot) {
            spawnLimit = Math.min(spawnLimit, 1);
        }
        if (originalSpawnCount > 0) {
            int remaining = Math.max(0, be.spawnerMobCap - before);
            if (remaining <= 0) {
                return;
            }
            spawnLimit = Math.min(spawnLimit, remaining);
        }
        if (spawnLimit > 0 && spawnLimit != originalSpawnCount) {
            be.setSpawnerSpawnCountTransient(spawnLimit);
            limitedSpawnCount = true;
        }

        try {
            CosmicSpawnerRuntime.tick(sl, pos, be, be.spawner);
        } finally {
            if (limitedSpawnCount) {
                be.setSpawnerSpawnCountTransient(originalSpawnCount);
            }
        }
    }

    void bossAdmitted(net.minecraft.server.level.ServerLevel server, List<Entity> members) {
        if (server.getBlockEntity(worldPosition) != this || !bossOneShot) return;
        if (SpawnerBossGroups.activeRun(server)) {
            bossHasSpawned = true;
            setChanged();
            server.removeBlock(worldPosition, false);
        } else if (SpawnerDevelopmentMigration.developmentWorld(server)) {
            SpawnerBossGroups.remember(server, this, members);
        }
    }

    // ----------------------------
    // Helpers for commands / UI
    // ----------------------------

    public void applySpawnerEntity(Level level, EntityType<?> type) {
        this.spawner.setEntityId(type, level, level.getRandom(), this.worldPosition);
        this.spawnerEntityId = String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(type));
        this.clientSpawnerDirty = true;
        invalidatePreviewEntityCache();

        // If boss one-shot is enabled, changing entity should rearm it.
        if (this.bossOneShot) {
            this.bossHasSpawned = false;
        }

        this.setChanged();
        if (!level.isClientSide()) markUpdated();
    }

    public void clearSpawnerEntity(Level level) {
        this.setSpawnBlocked(false);
        this.spawnerEntityId = "none";
        this.clientSpawnerDirty = true;
        invalidatePreviewEntityCache();

        // Clearing also rearms (safe default).
        if (this.bossOneShot) {
            this.bossHasSpawned = false;
        }

        this.setChanged();
        if (!level.isClientSide()) markUpdated();
    }


    public CosmicSpawnerPreset getSpawnerPreset() { return this.spawnerPreset; }

    /** A held stack edits one mask. Never replace the currently selected weighted entity. */
    public void setEquipmentOverride(CosmicSpawnerPreset preset) {
        if (isReadOnly()) throw new IllegalStateException("Unsupported spawner data");
        if ("none".equals(spawnerEntityId)) {
            setSpawnerPreset(preset);
            return;
        }
        this.spawnerPreset = preset;
        setChanged();
        markUpdated();
    }

    public void setSpawnerPreset(CosmicSpawnerPreset preset) {
        setSpawnerPresetInternal(preset);
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) markUpdated();
    }

    private void setSpawnerPresetInternal(CosmicSpawnerPreset preset) {
        this.spawnerPreset = preset;
        // A future preset may encode entity identity differently; keep the separately saved native identity.
        if (!preset.isFutureVersion()) {
            this.spawnerEntityId = preset.getEntityTypeId().toString();
            if (this.level != null) {
                BuiltInRegistries.ENTITY_TYPE.getOptional(preset.getEntityTypeId()).ifPresent(type -> this.spawner.setEntityId(type, this.level, this.level.getRandom(), this.worldPosition));
            }
        }
        this.clientSpawnerDirty = true;
        invalidatePreviewEntityCache();
    }

    public void clearSpawnerPreset() {
        this.spawnerPreset = null;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) markUpdated();
    }
    private static SpawnData forceFullBrightRules(SpawnData original) {
        CompoundTag entityCopy = original.getEntityToSpawn().copy();
        var anyLight = new net.minecraft.util.InclusiveRange<>(0, 15);
        SpawnData.CustomSpawnRules rules = new SpawnData.CustomSpawnRules(anyLight, anyLight);
        return new SpawnData(entityCopy, Optional.of(rules), original.getEquipment());
    }
}
