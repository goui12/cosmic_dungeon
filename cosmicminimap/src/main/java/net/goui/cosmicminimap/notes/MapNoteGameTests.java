package net.goui.cosmicminimap.notes;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.goui.cosmicdungeon.auth.Rank;
import net.goui.cosmicdungeon.auth.RankStore;
import net.goui.cosmicdungeon.dungeon.DungeonDefinition;
import net.goui.cosmicdungeon.dungeon.DungeonDefinitions;
import net.goui.cosmicdungeon.dungeon.DungeonInstanceTestLevel;
import net.minecraft.server.level.ServerLevel;
import net.goui.cosmicdungeon.gametest.FunctionGameTestSuite;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

public final class MapNoteGameTests {
    private MapNoteGameTests() {}

    public static void register(IEventBus bus) {
        var tests = new FunctionGameTestSuite(ResourceLocation.fromNamespaceAndPath("cosmicminimap", "notes_environment"));
        tests.add(ResourceLocation.fromNamespaceAndPath("cosmicminimap", "map_note_authority_and_template"),
                MapNoteGameTests::authorityAndTemplate);
        tests.register(bus);
    }

    private static void authorityAndTemplate(GameTestHelper test) {
        var definition = DungeonDefinitions.DUNGEON_1;
        var existing = test.getLevel().getServer().getLevel(definition.primaryDimension());
        if (existing != null) {
            exercise(test, definition, existing);
        } else {
            // The flat CI preset lacks the authored dungeon levels. Clone its registered generator
            // into a fresh, genuinely D1-keyed level; never alias an overworld as a template.
            try (var fixture = new DungeonInstanceTestLevel(test.getLevel(), definition.primaryDimension())) {
                exercise(test, definition, fixture.level());
            } catch (IOException error) {
                throw new IllegalStateException("Could not open or retire the D1 map-note fixture", error);
            }
        }
        test.succeed();
    }

    private static void exercise(GameTestHelper test, DungeonDefinition definition, ServerLevel template) {
        var server = test.getLevel().getServer();
        test.assertTrue(template != null && template.dimension().equals(definition.primaryDimension())
                        && server.getLevel(definition.primaryDimension()) == template,
                Component.literal("The native note test is exercising the live D1 template dimension."));
        var dispatcher = server.getCommands().getDispatcher();
        var player = new FakePlayer(template, new GameProfile(UUID.randomUUID(), "MapAuthor"));
        var ranks = RankStore.get(server);
        var feet = new BlockPos(5, template.getMaxY() - 8, 7);
        var oldFeet = template.getBlockState(feet);
        var oldGround = template.getBlockState(feet.below());
        var store = TemplateNotes.forDungeon(server, definition.id()).orElseThrow();
        String dimension = template.dimension().location().toString();
        String name = "QA" + UUID.randomUUID().toString().replace("-", "");
        String mixedCase = name.toLowerCase(Locale.ROOT);
        String text = "These stairs  lead down to the flooded hall. Turn left!";
        try {
            template.setBlockAndUpdate(feet.below(), Blocks.STONE.defaultBlockState());
            template.setBlockAndUpdate(feet, Blocks.AIR.defaultBlockState());
            player.setPos(Vec3.atBottomCenterOf(feet));
            var source = player.createCommandSourceStack();
            var map = dispatcher.getRoot().getChild("map");
            test.assertTrue(map != null && map.canUse(source) && !map.getChild("note").canUse(source),
                    Component.literal("Ordinary players keep /map and cannot author notes."));

            ranks.setRank(player.getUUID(), Rank.DEVELOPER);
            test.assertTrue(dispatcher.execute("map note new " + name + " " + text, source) == 1,
                    Component.literal("Developer authored a note in the editable template."));
            test.assertTrue(dispatcher.execute("map note new " + mixedCase + " replacement", source) == 0,
                    Component.literal("Case-only duplicate rejected."));
            test.assertTrue(store.at(dimension, feet).stream().anyMatch(note -> note.name().equals(name) && note.text().equals(text)),
                    Component.literal("The untouched original text and floor are indexed."));

            var parsed = dispatcher.parse("map note delete " + mixedCase, source);
            ranks.clearRank(player.getUUID());
            test.assertTrue(dispatcher.execute(parsed) == 0, Component.literal("Revoked developer authority blocks a queued deletion."));
            ranks.setRank(player.getUUID(), Rank.DEVELOPER);
            test.assertTrue(dispatcher.execute("map note delete " + mixedCase, source) == 1
                            && store.at(dimension, feet).stream().noneMatch(note -> note.name().equals(name)),
                    Component.literal("Mixed-case deletion removes the visible marker."));

            var visitor = new FakePlayer(server.overworld(), new GameProfile(player.getUUID(), "MapAuthor"));
            test.assertTrue(dispatcher.execute("map note new " + name + " Outside.", visitor.createCommandSourceStack()) == 0,
                    Component.literal("Developer authoring requires an editable template."));
        } catch (CommandSyntaxException invalid) {
            throw new IllegalStateException("Could not execute the registered map note commands", invalid);
        } finally {
            ranks.clearRank(player.getUUID());
            store.remove(name);
            template.setBlockAndUpdate(feet, oldFeet);
            template.setBlockAndUpdate(feet.below(), oldGround);
        }
    }
}
