package net.goui.cosmicdungeon.block.entity;

import java.util.List;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.SpawnData;

/** Inspect the stored types before ValueInput falls back to legacy defaults. Missing fields are legal. */
public final class SpawnerSaveShape {
    private SpawnerSaveShape() {}

    private static boolean integer(CompoundTag tag, String key, int min, int max) {
        if (!tag.contains(key)) return true;
        double n = tag.getDoubleOr(key, Double.NaN);
        return n >= min && n <= max && n == Math.rint(n);
    }

    private static boolean compound(CompoundTag tag, String key) {
        return !tag.contains(key) || tag.get(key) instanceof CompoundTag;
    }

    private static boolean entity(CompoundTag tag, String key) {
        if (!tag.contains(key)) return true;
        String id = tag.getStringOr(key, "");
        return !id.isBlank() && ResourceLocation.tryParse(id) != null;
    }

    private static boolean spawn(Tag entry) {
        if (!(entry instanceof CompoundTag data) || !(data.get("entity") instanceof CompoundTag mob)) return false;
        // Vanilla treats a present but undecodable light range as an omitted range.
        var rules = data.getCompoundOrEmpty("custom_spawn_rules");
        for (String field : List.of("block_light_limit","sky_light_limit"))
            if (rules.contains(field) && !decodes(net.minecraft.util.InclusiveRange.INT, rules.get(field))) return false;
        return entity(mob, "id") && CosmicSpawnDataRules.canTag(mob)
                && compound(data, "custom_spawn_rules") && compound(data, "equipment");
    }

    /** Empty on success. Do not require all item IDs/components to exist in the current registry. */
    public static String problem(CompoundTag block) {
        if (!integer(block, CosmicSpawnerBlockEntity.DATA_VERSION_KEY, 1, CosmicSpawnerBlockEntity.CURRENT_DATA_VERSION))
            return CosmicSpawnerBlockEntity.DATA_VERSION_KEY;
        if (!compound(block, "SpawnerPreset")) return "SpawnerPreset";
        var preset = block.getCompoundOrEmpty("SpawnerPreset");
        if (!integer(preset, "presetVersion", 1, CosmicSpawnerPreset.PRESET_VERSION)) return "presetVersion";
        if (!entity(block, "SpawnerEntityId")) return "SpawnerEntityId";
        if (!entity(preset, "entityType")) return "entityType";
        for (String key : List.of("entityFlags", "intrinsicDrops", "intrinsicDropRules"))
            if (!compound(preset, key)) return key;
        for (var slot : CosmicSpawnerPreset.Slot.values()) {
            if (!compound(preset, "eq_" + slot.id)) return "eq_" + slot.id;
            String drop = "drop_" + slot.id;
            if (preset.contains(drop) && !Double.isFinite(preset.getDoubleOr(drop, Double.NaN))) return drop;
        }
        for (String key : List.of("BossOneShot", "BossHasSpawned"))
            if (!integer(block, key, 0, 1)) return key;
        for (String key : List.of("MinSpawnDelay", "MaxSpawnDelay", "SpawnCount", "SpawnRange",
                "MaxNearbyEntities"))
            if (!integer(block, key, 0, Short.MAX_VALUE)) return key;
        // A nonpositive native activation range is an existing unrestricted-range setting.
        if (!integer(block, "RequiredPlayerRange", Short.MIN_VALUE, Short.MAX_VALUE)) return "RequiredPlayerRange";
        if (!integer(block, "Delay", -1, Short.MAX_VALUE)) return "Delay";
        if (!integer(block, "SpawnerMobCap", 0, Integer.MAX_VALUE)) return "SpawnerMobCap";
        try { SpawnerTraits.read(block); }
        catch (IllegalArgumentException malformed) { return SpawnerTraits.KEY; }
        if (!SpawnerMobScale.valid(SpawnerMobScale.read(block))) return SpawnerMobScale.KEY;
        // SpawnData normalizes entity IDs in its constructor. Always decode detached tags.
        if (block.contains("SpawnData") && (!spawn(block.get("SpawnData"))
                || !decodes(SpawnData.CODEC, block.get("SpawnData")))) return "SpawnData";
        if (block.contains("SpawnPotentials")) {
            if (!(block.get("SpawnPotentials") instanceof ListTag rows)) return "SpawnPotentials";
            long total = 0;
            for (Tag value : rows) {
                if (!(value instanceof CompoundTag row) || !integer(row, "weight", 0, Integer.MAX_VALUE)
                        || !spawn(row.get("data"))) return "SpawnPotentials";
                total += row.getIntOr("weight", 1);
                if (total > Integer.MAX_VALUE) return "SpawnPotentials.weight";
            }
            if (!decodes(SpawnData.LIST_CODEC, rows)) return "SpawnPotentials";
        }
        return "";
    }

    private static boolean decodes(com.mojang.serialization.Codec<?> codec, Tag value) {
        try { return codec.parse(NbtOps.INSTANCE, value.copy()).isSuccess(); }
        catch (RuntimeException malformed) { return false; }
    }
}
