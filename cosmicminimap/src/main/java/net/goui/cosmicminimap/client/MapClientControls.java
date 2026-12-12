package net.goui.cosmicminimap.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.goui.cosmicdungeon.client.SkillInputPolicy;
import net.goui.cosmicminimap.MapSessionPayload;
import net.goui.cosmicminimap.PartyPositions;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "cosmicminimap", value = Dist.CLIENT)
public final class MapClientControls {
    private static final SkillInputPolicy.Presses presses = new SkillInputPolicy.Presses();
    private static KeyMapping corner, full;
    private MapClientControls() {}

    /** Register mod-bus listeners separately from the physical input events. */
    public static void register(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> {
            var category = new KeyMapping.Category(ResourceLocation.fromNamespaceAndPath("cosmicminimap", "map"));
            e.registerCategory(category);
            corner = new KeyMapping("key.cosmicminimap.corner", KeyConflictContext.IN_GAME, KeyModifier.NONE,
                    InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, category);
            full = new KeyMapping("key.cosmicminimap.full", KeyConflictContext.IN_GAME, KeyModifier.ALT,
                    InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, category);
            e.register(corner);
            e.register(full);
        });
        bus.addListener((RegisterClientPayloadHandlersEvent e) ->
                e.register(PartyPositions.TYPE, (packet, context) -> PartyMarkers.replace(packet.runId(), packet.dimension(),
                        packet.dots().stream().map(d -> new PartyMarkers.Marker(d.id(), d.mercenary(), d.x(), d.y(), d.z())).toList())));
        bus.addListener((RegisterClientPayloadHandlersEvent e) ->
                e.register(MapSessionPayload.TYPE, (packet, context) -> MapClientSession.receive(packet)));
    }

    static Component cornerLabel() { return label(corner); }
    static Component fullLabel() { return label(full); }
    private static Component label(KeyMapping binding) {
        return binding == null || binding.isUnbound() ? Component.translatable("key.cosmicdungeon.unbound")
                : binding.getTranslatedKeyMessage();
    }

    private static SkillInputPolicy.Input input(InputConstants.Key key) {
        var device = key.getType() == InputConstants.Type.MOUSE ? SkillInputPolicy.Device.MOUSE
                : key.getType() == InputConstants.Type.SCANCODE ? SkillInputPolicy.Device.SCANCODE : SkillInputPolicy.Device.KEY;
        return new SkillInputPolicy.Input(device, key.getValue());
    }
    private static boolean matches(KeyMapping binding, InputConstants.Key key, SkillInputPolicy.Modifier actual) {
        if (binding == null || binding.isUnbound() || !key.equals(binding.getKey())) return false;
        var expected = switch (binding.getKeyModifier()) {
            case ALT -> SkillInputPolicy.Modifier.ALT;
            case CONTROL -> SkillInputPolicy.Modifier.CONTROL;
            case SHIFT -> SkillInputPolicy.Modifier.SHIFT;
            default -> SkillInputPolicy.Modifier.NONE;
        };
        return expected == actual;
    }
    private static boolean activate(InputConstants.Key key, int modifiers) {
        var mc = Minecraft.getInstance();
        if (MapClientSession.current().isEmpty() || mc.getOverlay() != null || !mc.isWindowActive()
                || mc.screen != null && !MapClientSession.fullOpen()) return false;
        var exact = SkillInputPolicy.modifier(modifiers, InputConstants.MOD_CONTROL, input(key));
        if (matches(full, key, exact)) {
            MapClientSession.toggleFull();
            return true;
        }
        if (mc.screen == null && matches(corner, key, exact)) {
            MapClientSession.toggleCorner();
            return true;
        }
        return false;
    }

    @SubscribeEvent public static void key(InputEvent.Key event) {
        var key = InputConstants.getKey(event.getKeyEvent());
        if (event.getAction() == InputConstants.RELEASE) presses.release(input(key));
        else if (event.getAction() == InputConstants.PRESS && Minecraft.getInstance().screen == null && presses.press(input(key)))
            activate(key, event.getModifiers());
    }
    @SubscribeEvent public static void screenKey(ScreenEvent.KeyPressed.Pre event) {
        if (!MapClientSession.fullOpen()) return;
        var key = InputConstants.getKey(event.getKeyEvent());
        if (presses.press(input(key)) && activate(key, event.getModifiers())) event.setCanceled(true);
    }
    @SubscribeEvent public static void screenRelease(ScreenEvent.KeyReleased.Pre event) {
        presses.release(input(InputConstants.getKey(event.getKeyEvent())));
    }
    @SubscribeEvent public static void mouse(InputEvent.MouseButton.Pre event) {
        var key = InputConstants.Type.MOUSE.getOrCreate(event.getButton());
        if (event.getAction() == InputConstants.RELEASE) presses.release(input(key));
        else if (event.getAction() == InputConstants.PRESS && presses.press(input(key)) && activate(key, event.getModifiers()))
            event.setCanceled(true);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (corner != null) while (corner.consumeClick()) { }
        if (full != null) while (full.consumeClick()) { }
        var mc = Minecraft.getInstance();
        if (mc.player == null || !mc.isWindowActive()) presses.clear();
    }
}
