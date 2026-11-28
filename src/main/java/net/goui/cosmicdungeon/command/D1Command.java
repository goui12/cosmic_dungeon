package net.goui.cosmicdungeon.command;

import com.mojang.brigadier.CommandDispatcher;
import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.dungeon.*;
import net.goui.cosmicdungeon.dungeon.d1.*;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;

public final class D1Command {
    private D1Command() {}
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        ForfeitCommand.register(dispatcher);
        net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrCompanions.register(dispatcher);
        net.goui.cosmicdungeon.item.identity.D1ItemAuthoring.register(dispatcher);
         net.goui.cosmicdungeon.dungeon.ChopRecoveryCommand.register(dispatcher);
        net.goui.cosmicdungeon.achievement.d1.D1JournalAuthoring.register(dispatcher);
        net.goui.cosmicdungeon.npc.tamsin.TamsinService.register(dispatcher);
        net.goui.cosmicdungeon.npc.tamsin.D1PartyService.register(dispatcher);
        dispatcher.register(Commands.literal("d1")
                .then(Commands.literal("unready").executes(ctx->{
                    net.goui.cosmicdungeon.block.custom.ClassSelectorReadyManager.withdraw(ctx.getSource().getPlayerOrException());return 1;
                }))
                .then(Commands.literal("recover").executes(ctx -> {
                    int count = net.goui.cosmicdungeon.item.identity.ProtectedItemRecovery.claim(ctx.getSource().getPlayerOrException());
                    ctx.getSource().sendSuccess(() -> Component.literal("Returned " + count + " protected items."), false);
                    return count;
                }))
                .then(Commands.literal("stats").executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    var totals = D1LifetimeData.get(ctx.getSource().getServer()).totals(player.getUUID());
                    ctx.getSource().sendSuccess(() -> Component.literal("D1 lifetime: " + totals.completions()
                            + " completions, " + totals.spectralBlooms() + " recovered Blooms, "
                            + totals.lesserBlooms() + " Lesser Blooms, " + totals.successfulKills() + " hostile kills in successful runs."), false);
                    return 1;
                }))
                .then(Commands.literal("claim").executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    if (DungeonRunRegistryData.get(ctx.getSource().getServer()).findRunForPlayer(player.getUUID()).isPresent()) {
                        ctx.getSource().sendFailure(Component.literal("Finish the dungeon reset before claiming stored belongings."));
                        return 0;
                    }
                    int count = D1StoredInventoryData.get(ctx.getSource().getServer()).claim(player);
                    ctx.getSource().sendSuccess(() -> Component.literal("Returned " + count + " stored items."), false);
                    return count;
                }))
                .then(Commands.literal("watson").requires(AccessPolicy::requireDeveloperOrConsole)
                        .then(Commands.literal("set").then(Commands.argument("position", BlockPosArgument.blockPos())
                                .executes(ctx -> {
                                    var source = ctx.getSource();
                                    var level = source.getLevel();
                                    if (!DungeonDefinitions.DUNGEON_1.containsDimension(level.dimension())) {
                                        source.sendFailure(Component.literal("Place Watson in a Dungeon 1 template world."));
                                        return 0;
                                    }
                                    var existing = WatsonMarkerData.templateSite(source.getServer());
                                    if (existing.isPresent()) {
                                        source.sendFailure(net.goui.cosmicdungeon.block.custom.JohnWatsonBlock.duplicate(existing.get()));
                                        return 0;
                                    }
                                    var pos = BlockPosArgument.getLoadedBlockPos(ctx, "position");
                                    var blocked = net.goui.cosmicdungeon.achievement.plantflags.WatsonFlagPads.blockedColumn(level, pos);
                                    if (blocked.isPresent()) {
                                        source.sendFailure(Component.literal("Make room for a wool flag pad at " + blocked.get().toShortString() + "."));
                                        return 0;
                                    }
                                    if (!level.getBlockState(pos).canBeReplaced()
                                            || !level.setBlockAndUpdate(pos, net.goui.cosmicdungeon.block.ModBlocks.JOHN_WATSON.get().defaultBlockState())) {
                                        source.sendFailure(Component.literal("Choose an empty location for the Watson marker."));
                                        return 0;
                                    }
                                    source.sendSuccess(() -> Component.literal("Watson marker placed. Save the dungeon template to publish it."), true);
                                    return 1;
                                })))
                        .then(Commands.literal("goto").executes(ctx -> {
                            var player = ctx.getSource().getPlayerOrException();
                            var site = WatsonMarkerData.templateSite(ctx.getSource().getServer());
                            if (site.isEmpty() || !net.goui.cosmicdungeon.rift.SafeTeleportUtil.teleportSafely(player,
                                    site.get().level(), site.get().pos().above(), player.getYRot(), player.getXRot())) {
                                ctx.getSource().sendFailure(Component.literal("No safe arrival at the Watson marker."));
                                return 0;
                            }
                            return 1;
                        }))
                        .then(Commands.literal("status").executes(ctx -> {
                            var server = ctx.getSource().getServer();
                            var site = WatsonMarkerData.templateSite(server);
                            var legacy = D1WatsonData.get(server);
                            ctx.getSource().sendSuccess(() -> Component.literal(site.map(point -> "Watson marker: "
                                    + point.level().dimension().location() + " " + point.pos().toShortString())
                                    .orElseGet(() -> legacy.configured() ? "No authored marker. Legacy location for older snapshots: "
                                            + legacy.dimension() + " " + legacy.pos().toShortString() : "No Watson marker is configured.")), false);
                            return 1;
                        }))));
    }
}
