package net.goui.cosmicdungeon.block.entity;

import com.google.gson.JsonObject;
import net.goui.cosmicdungeon.command.SpawnerPresetFileStore;
import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpawnerOwnerTest {
    private static CompoundTag source() {
        var entity = new CompoundTag();
        entity.putString("id", "minecraft:silverfish");
        var tags = new ListTag();
        for (String tag : new String[]{"cosmic_spawner_-34_70_22", "cosmic_spawner_4_5_6", "author", "cosmic_spawner_note"})
            tags.add(StringTag.valueOf(tag));
        entity.put("Tags", tags);
        var riders = new ListTag();
        riders.add(entity.copy());
        entity.put("Passengers", riders);
        var data = new CompoundTag();
        data.put("entity", entity);
        var row = new CompoundTag();
        row.put("data", data.copy());
        row.putInt("weight", 7);
        var choices = new ListTag();
        choices.add(row);
        var block = new CompoundTag();
        block.putString("SpawnerEntityId", "minecraft:silverfish");
        block.put("SpawnData", data);
        block.put("SpawnPotentials", choices);
        return block;
    }

    private static void check(CompoundTag entity, String marker) {
        var tags = entity.getListOrEmpty("Tags");
        assertEquals(marker == null ? 2 : 3, tags.size());
        assertTrue(tags.contains(StringTag.valueOf("author")));
        assertTrue(tags.contains(StringTag.valueOf("cosmic_spawner_note")));
        if (marker != null) assertTrue(tags.contains(StringTag.valueOf(marker)));
        for (Tag child : entity.getListOrEmpty("Passengers")) check((CompoundTag) child, marker);
    }

    @Test void tenCopiesPartialCompleteAndWorldEditKeepTheirOwnOriginAndPassengers() {
        var original = source();
        var image = original.copy();
        for (int format = 1; format <= 4; format++) {
            var json = new JsonObject();
            json.addProperty("formatVersion", format);
            json.addProperty("entityTypeId", "minecraft:silverfish");
            if (format == 4) json.addProperty("blockEntitySnbt", original.toString());
            var loaded = SpawnerPresetFileStore.decode(json);
            var before = loaded.configuration();
            for (int i = 0; i < 10; i++) {
                var block = loaded.applyTo(original);
                var marker = "cosmic_spawner_" + i + "_71_-1";
                var row = (CompoundTag) block.getListOrEmpty("SpawnPotentials").get(0);
                assertEquals(7, row.getIntOr("weight", 0));
                for (var choice : java.util.List.of(block.getCompoundOrEmpty("SpawnData"), row.getCompoundOrEmpty("data"))) {
                    var mob = choice.getCompoundOrEmpty("entity");
                    check(mob, null);
                    var emitted = CosmicSpawnDataRules.tagged(mob, marker, null);
                    check(emitted, marker);
                    assertEquals(emitted, CosmicSpawnDataRules.tagged(emitted, marker, null));
                }
                check(CosmicSpawnDataRules.tagged(image.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity"),
                        marker, null), marker);
            }
            assertEquals(before, loaded.configuration());
            assertEquals(image, original);
        }
    }

    @Test void invalidNestedTagsDoNotEraseAuthoredEvidence() {
        var entity = source().getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity");
        ((CompoundTag) entity.getListOrEmpty("Passengers").get(0)).putString("Tags", "bad data");
        assertFalse(CosmicSpawnDataRules.canTag(entity));
        assertEquals(entity, CosmicSpawnDataRules.tagged(entity, "cosmic_spawner_1_2_3", null));
    }
}
