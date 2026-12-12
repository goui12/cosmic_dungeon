package net.goui.cosmicdungeon.block.entity;

import java.util.Objects;
import net.minecraft.nbt.*;

/** A copied spawn description is a template. Only the emitting block can supply its origin. */
public final class CosmicSpawnDataRules {
    private CosmicSpawnDataRules() {}

    public static boolean canTag(CompoundTag original) {
        if (original.contains("Tags")) {
            if (!(original.get("Tags") instanceof ListTag list)) return false;
            int authored = 0;
            for (Tag value : list) {
                if (!(value instanceof StringTag)) return false;
                if (CosmicSpawnerEntities.position(value.asString().orElse("")) == null) authored++;
            }
            // Minecraft bounds entity tags. Do not evict an authored tag to make space.
            if (authored >= 1024) return false;
        }
        if (!original.contains("Passengers")) return true;
        if (!(original.get("Passengers") instanceof ListTag children)) return false;
        for (Tag child : children)
            if (!(child instanceof CompoundTag passenger) || !canTag(passenger)) return false;
        return true;
    }

    public static CompoundTag tagged(CompoundTag original, String marker, String fallbackEntity) {
        var copy = original.copy();
        if (!canTag(copy)) return copy;
        if (!copy.contains("id") && fallbackEntity != null) copy.putString("id", fallbackEntity);
        replaceOrigin(copy, Objects.requireNonNull(marker));
        return copy;
    }

    /** Only call on detached configurations. Files, current choices and weighted alternatives carry no source address. */
    public static void detach(CompoundTag config) {
        detachChoice(config.getCompoundOrEmpty("SpawnData"));
        for (Tag choice : config.getListOrEmpty("SpawnPotentials"))
            if (choice instanceof CompoundTag row) detachChoice(row.getCompoundOrEmpty("data"));
    }

    private static void detachChoice(CompoundTag choice) {
        var entity = choice.getCompoundOrEmpty("entity");
        if (canTag(entity)) replaceOrigin(entity, null);
    }

    private static void replaceOrigin(CompoundTag mob, String marker) {
        var tags = mob.getListOrEmpty("Tags");
        tags.removeIf(value -> CosmicSpawnerEntities.position(value.asString().orElse("")) != null);
        if (marker != null) {
            tags.add(StringTag.valueOf(marker));
            mob.put("Tags", tags);
        }
        for (Tag child : mob.getListOrEmpty("Passengers")) replaceOrigin((CompoundTag) child, marker);
    }
}
