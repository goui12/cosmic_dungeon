package net.goui.cosmicdungeon.region;

import net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class RegionAuthoring {
    public static final String HINT = "Create regions in the development world. This temporary dungeon uses the template's regions.";
    private RegionAuthoring() {}

    public static boolean temporary(ResourceKey<Level> dimension) {
        return DungeonInstanceSlots.slotOf(dimension).isPresent();
    }

    public static boolean temporary(String dimension) {
        var id = ResourceLocation.tryParse(dimension);
        return id != null && temporary(ResourceKey.create(Registries.DIMENSION, id));
    }
}
