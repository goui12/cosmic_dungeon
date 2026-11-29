package net.goui.cosmicminimap.notes;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.dungeon.DungeonDefinitions;
import net.goui.cosmicminimap.MapCommandEvent;
import net.goui.cosmicminimap.MapContext;
import net.goui.cosmicminimap.MapRuns;
import net.goui.cosmicminimap.MapSessionChangedEvent;
import net.goui.cosmicminimap.discovery.DiscoveryService;
import net.goui.cosmicminimap.discovery.MapCellDiscoveredEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = "cosmicminimap")
public final class MapNotes {
    private MapNotes() {}

    @SubscribeEvent
    public static void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(NoteUpdate.TYPE, NoteUpdate.CODEC);
    }

    @SubscribeEvent
    public static void commands(MapCommandEvent event) {
        event.root().then(Commands.literal("note")
                .requires(source -> source.getEntity() instanceof ServerPlayer player && AccessPolicy.isDeveloper(player))
                .then(Commands.literal("new").then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx ->
                                edit(ctx.getSource(), StringArgumentType.getString(ctx, "name"),
                                        StringArgumentType.getString(ctx, "text"))))))
                .then(Commands.literal("delete").then(Commands.argument("name", StringArgumentType.word()).executes(ctx ->
                        edit(ctx.getSource(), StringArgumentType.getString(ctx, "name"), null)))));
    }

    private static int edit(CommandSourceStack source, String name, String text) {
        if (!(source.getEntity() instanceof ServerPlayer player) || !AccessPolicy.isDeveloper(player))
            return fail(source, "Only a dungeon developer can edit map notes.");
        var dungeon = DungeonDefinitions.byDimension(player.level().dimension()).orElse(null);
        if (dungeon == null) return fail(source, "Edit map notes inside an editable dungeon template.");
        var store = TemplateNotes.forDungeon(source.getServer(), dungeon.id()).orElse(null);
        if (store == null) return fail(source, "The dungeon template is unavailable.");

        MapNote note;
        if (text == null) {
            note = store.remove(name).orElse(null);
            if (note == null) return fail(source, "No map note named " + name + " exists in this dungeon.");
        } else {
            if (text.isBlank()) return fail(source, "Enter the text to display on the map.");
            // Use the same cell convention as the sight survey (block above the floor surface).
            // A developer can author while flying, or while standing halfway up a stair or slab.
            Vec3 start = player.position().add(0, 0.02, 0);
            var floor = player.level().clip(new ClipContext(start, new Vec3(start.x, player.level().getMinY() - 1, start.z),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (floor.getType() == HitResult.Type.MISS) return fail(source, "Place the note above a dungeon floor.");
            note = new MapNote(name, player.level().dimension().location().toString(), floor.getBlockPos().above(), text);
            if (!store.add(note)) return fail(source, "A map note named " + name + " already exists in this dungeon.");
        }

        updateDiscoveredPlayers(source.getServer(), dungeon.id(), note, text == null);
        source.sendSuccess(() -> Component.literal((text == null ? "Deleted " : "Created ") + "map note " + note.name() + "."), false);
        return 1;
    }

    private static int fail(CommandSourceStack source, String reason) {
        source.sendFailure(Component.literal(reason));
        return 0;
    }

    private static void updateDiscoveredPlayers(MinecraftServer server, String dungeon, MapNote note, boolean deleted) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            var context = MapRuns.current(player).orElse(null);
            if (context != null && context.dungeonId().equals(dungeon) && context.templateDimensionId().equals(note.dimension())
                    && DiscoveryService.hasDiscovered(player, context, note.pos())) {
                NoteDelivery.send(player, context, note, deleted);
            }
        }
    }

    @SubscribeEvent
    public static void discovered(MapCellDiscoveredEvent event) {
        var context = event.context();
        var store = TemplateNotes.forDungeon(event.player().level().getServer(), context.dungeonId()).orElse(null);
        if (store == null) return;
        for (var note : store.at(context.templateDimensionId(), event.position())) {
            NoteDelivery.send(event.player(), context, note, false);
        }
    }

    @SubscribeEvent
    public static void session(MapSessionChangedEvent event) {
        var context = event.current().orElse(null);
        if (context == null) return;
        var player = event.player();
        var store = TemplateNotes.forDungeon(player.level().getServer(), context.dungeonId()).orElse(null);
        if (store == null) return;
        store.visitDiscovered(context.templateDimensionId(),
                pos -> DiscoveryService.hasDiscovered(player, context, pos),
                note -> NoteDelivery.send(player, context, note, false));
    }
}
