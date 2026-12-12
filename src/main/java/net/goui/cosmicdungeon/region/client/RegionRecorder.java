package net.goui.cosmicdungeon.region.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.goui.cosmicdungeon.network.RegionRecordingPayloads.*;
import net.goui.cosmicdungeon.region.RegionBounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Start, sampling, preview and Cancel stay local. Only Stop sends a request. */
@EventBusSubscriber(modid="cosmicdungeon", value=Dist.CLIENT)
public final class RegionRecorder {
    private static Access grant;
    private static ClientLevel world;
    private static RegionBounds feet;
    private static String name;
    private RegionRecorder() {}

    public static boolean authorized() {
        var mc = Minecraft.getInstance();
        return grant != null && mc.level != null && mc.player != null && mc.player.isAlive()
                && mc.level.dimension().location().equals(grant.dimension());
    }

    public static void accept(Access next) {
        if (feet != null && !next.equals(grant)) cancel(true);
        if (Access.DISABLED.equals(next.session()) || grant != null && !grant.dimension().equals(next.dimension()))
            RegionLookClient.clear();
        grant = Access.DISABLED.equals(next.session()) ? null : next;
    }

    private static void message(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.literal(text), false);
    }
    private static void cancel(boolean announce) {
        if (announce && feet != null) message("Cancelled recording " + name + ". Nothing saved.");
        world = null;
        feet = null;
        name = null;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        grant = null;
        RegionLookClient.clear();
        cancel(false);
    }

    @SubscribeEvent public static void commands(RegisterClientCommandsEvent event) {
        var region = Commands.literal("region").requires(src -> authorized());
        var argument = Commands.argument("regionName", StringArgumentType.word());
        for (String action : java.util.List.of("start","stop","cancel")) {
            argument.then(Commands.literal(action).executes(ctx -> command(StringArgumentType.getString(ctx, "regionName"), action)));
        }
        event.getDispatcher().register(region.then(Commands.literal("record").then(argument)));
    }

    private static int command(String requested, String action) {
        var mc = Minecraft.getInstance();
        if (!authorized() || world != null && world != mc.level) { cancel(true); return 0; }
        if (!RegionBounds.validName(requested)) { message("Use a region name of 1–64 letters, digits, +, -, . or _."); return 0; }
        if ("start".equals(action)) {
            if (net.goui.cosmicdungeon.region.RegionAuthoring.temporary(mc.level.dimension())) {
                message(net.goui.cosmicdungeon.region.RegionAuthoring.HINT); return 0;
            }
            if (feet != null) { message("Stop or cancel " + name + " first."); return 0; }
            world = mc.level;
            name = requested;
            feet = RegionBounds.start(mc.player.blockPosition());
            message("Recording " + name + ". Finish with /region record " + name + " stop");
            display();
            return 1;
        }
        if (!requested.equals(name)) { message(feet == null ? "No region recording." : "Currently recording " + name + "."); return 0; }
        if ("cancel".equals(action)) { cancel(true); return 1; }
        feet = feet.visit(mc.player.blockPosition());
        ClientPacketDistributor.sendToServer(new Submit(grant.session(), grant.dimension(), name, feet.padded(world.getMaxY())));
        cancel(false);
        return 1;
    }

    private static void display() {
        Minecraft.getInstance().player.displayClientMessage(Component.literal("Recording " + name + " • "
                + feet.padded(world.getMaxY()).dimensions()), true);
    }
    @SubscribeEvent public static void sample(ClientTickEvent.Post event) {
        if (feet == null) return;
        var mc = Minecraft.getInstance();
        if (!authorized() || mc.level != world) { cancel(true); return; }
        var last = feet;
        feet = feet.visit(mc.player.blockPosition());
        if (feet != last || mc.player.tickCount % 20 == 0) display();
    }
    static RegionLookClient.RenderRegion preview() {
        if (feet == null || world != Minecraft.getInstance().level || !authorized()) return null;
        var box = feet.padded(world.getMaxY());
        return new RegionLookClient.RenderRegion(name, box.min(), box.max());
    }
}
