package net.goui.cosmicdungeon.command;

import java.util.List;
import java.util.Optional;
import net.goui.cosmicdungeon.dungeon.DungeonDefinitions;
import net.goui.cosmicdungeon.dungeon.DungeonInstanceSlots;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData.RunRecord;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class RiftDestinationCommandTest {
    @Test void pairedTemplateDestinationsFollowTheInspectedRunInBothDirections() {
        var dungeon = DungeonDefinitions.DUNGEON_1;
        var primary = dungeon.primaryDimension();
        var nether = dungeon.dimensions().get(1);
        for (long generation : List.of(0L, 101L, 102L)) {
            var mapping = generation == 0 ? DungeonInstanceSlots.mapping(dungeon, 3)
                    : DungeonInstanceSlots.mapping(dungeon, 3, generation);
            var dimensions = mapping.values().stream().map(key -> key.location().toString()).toList();
            var owner = Optional.of(run(Math.max(1, generation), dimensions, "ACTIVE"));
            assertEquals(Optional.of(mapping.get(nether)),
                    RiftDestinationCommand.inspectionDimension(mapping.get(primary), nether, owner));
            assertEquals(Optional.of(mapping.get(primary)),
                    RiftDestinationCommand.inspectionDimension(mapping.get(nether), primary, owner));
            assertEquals(Optional.of(Level.OVERWORLD),
                    RiftDestinationCommand.inspectionDimension(mapping.get(nether), Level.OVERWORLD, owner));
        }
        assertEquals(Optional.of(nether), RiftDestinationCommand.inspectionDimension(Level.OVERWORLD, nether, Optional.empty()));
    }

    @Test void staleOrResettingInspectionsCannotSilentlyLandInTheTemplate() {
        var dungeon = DungeonDefinitions.DUNGEON_1;
        var source = DungeonInstanceSlots.primary(3);
        var target = dungeon.primaryDimension();
        assertTrue(RiftDestinationCommand.inspectionDimension(source, target, Optional.empty()).isEmpty());
        var resetting = run(1, DungeonInstanceSlots.dimensionIds(3), "RESETTING");
        assertTrue(RiftDestinationCommand.inspectionDimension(source, target, Optional.of(resetting)).isEmpty());
        var invalid = run(1, List.of(source.location().toString()), "ACTIVE");
        assertTrue(RiftDestinationCommand.inspectionDimension(source, target, Optional.of(invalid)).isEmpty());
    }

    private static RunRecord run(long id, List<String> dimensions, String state) {
        return new RunRecord(id, "dungeon_1", "minecraft:overworld", 0, dimensions, 3,
                state, "", 0, List.of(), List.of(), List.of());
    }
}
