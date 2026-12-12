// file: src/main/java/net/goui/cosmicdungeon/client/SpawnerPresetKeybindClient.java
package net.goui.cosmicdungeon.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.goui.cosmicdungeon.network.payload.SpawnerPresetKeybindPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import java.util.*;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class SpawnerPresetKeybindClient {
    private SpawnerPresetKeybindClient() {}

    private static final KeyMapping[] KEYBINDS = new KeyMapping[]{
            new KeyMapping(
                    "key.cosmicdungeon.spawner_preset_1",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_KP_1,
                    CosmicDungeonKeybindCategories.COSMIC_DUNGEON
            ),
            new KeyMapping(
                    "key.cosmicdungeon.spawner_preset_2",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_KP_2,
                    CosmicDungeonKeybindCategories.COSMIC_DUNGEON
            ),
            new KeyMapping(
                    "key.cosmicdungeon.spawner_preset_3",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_KP_3,
                    CosmicDungeonKeybindCategories.COSMIC_DUNGEON
            ),
            new KeyMapping(
                    "key.cosmicdungeon.spawner_preset_4",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_KP_4,
                    CosmicDungeonKeybindCategories.COSMIC_DUNGEON
            ),
            new KeyMapping(
                    "key.cosmicdungeon.spawner_preset_5",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_KP_5,
                    CosmicDungeonKeybindCategories.COSMIC_DUNGEON
            )
    };

    /**
     * MOD BUS event.
     *
     * Registered from CosmicDungeonClient.init(modEventBus) using:
     * modEventBus.addListener(SpawnerPresetKeybindClient::registerKeyMappings);
     */
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        for (KeyMapping keybind : KEYBINDS) {
            event.register(keybind);
        }
    }

    private static final InputConstants.Key[] PREVIOUS = new InputConstants.Key[KEYBINDS.length];
    private static long warningUntil;
    private static boolean initialized;

    private static boolean repair(Minecraft mc) {
        int changed = -1, count = 0;
        for (int i = 0; i < KEYBINDS.length; i++) {
            if (!KEYBINDS[i].getKey().equals(PREVIOUS[i])) {
                changed = i;
                count++;
            }
        }
        if (count == 0) return false;
        boolean manual = initialized && count == 1 && mc.screen instanceof KeyBindsScreen;
        initialized = true;
        var assigned = new ArrayList<String>();
        var defaults = new ArrayList<String>();
        var other = new HashSet<String>();
        for (var preset : KEYBINDS) {
            assigned.add(preset.isUnbound() ? "" : preset.getKey().getName());
            defaults.add(preset.getDefaultKey().getName());
        }
        if (manual) {
            var presets = Arrays.asList(KEYBINDS);
            for (var key : mc.options.keyMappings)
                if (!presets.contains(key) && !key.isUnbound()) other.add(key.getKey().getName());
        }
        var resets = SpawnerKeyConflicts.resets(assigned, defaults, other, manual ? changed : -1);
        resets.stream().forEach(i -> {
            var key = KEYBINDS[i];
            key.setKeyModifierAndCode(key.getDefaultKeyModifier(), key.getDefaultKey());
        });
        for (int i = 0; i < KEYBINDS.length; i++) PREVIOUS[i] = KEYBINDS[i].getKey();
        if (resets.isEmpty()) return false;
        KeyMapping.resetMapping();
        if (mc.screen instanceof KeyBindsScreen screen) {
            warningUntil = net.minecraft.Util.getMillis() + 3500;
            for (var child : screen.children())
                if (child instanceof KeyBindsList list) list.resetMappingAndUpdateButtons();
        }
        mc.options.save();
        return true;
    }

    public static void renderWarning(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof KeyBindsScreen screen) || net.minecraft.Util.getMillis() >= warningUntil) return;
        var font = Minecraft.getInstance().font;
        var g = event.getGuiGraphics();
        g.fill(0, 0, screen.width, 13, 0xF0180808);
        g.drawCenteredString(font, "Spawner preset conflict: choose a different key", screen.width / 2, 2, 0xFFFF5555);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.options == null) return;
        repair(mc);
        // Native click queues are drained only. A held key or delayed tick cannot repeat an application.
        for (var key : KEYBINDS) while (key.consumeClick()) {}
    }

    public static void key(InputEvent.Key event) {
        if (event.getAction() == InputConstants.PRESS) press(InputConstants.getKey(event.getKeyEvent()));
    }

    public static void mouse(InputEvent.MouseButton.Post event) {
        if (event.getAction() == InputConstants.PRESS) press(InputConstants.Type.MOUSE.getOrCreate(event.getButton()));
    }

    private static void press(InputConstants.Key input) {
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.level == null || mc.player == null || repair(mc)) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        for (int i = 0; i < KEYBINDS.length; i++) {
            if (KEYBINDS[i].isUnbound() || !KEYBINDS[i].isActiveAndMatches(input)) continue;
            // Use NeoForge's exact modifier/context priority. A modified non-preset action
            // may own this press even when our unmodified default also matches the raw key.
            var lookup = new net.neoforged.neoforge.client.settings.KeyMappingLookup();
            for (var mapping : mc.options.keyMappings) {
                if (!mapping.isUnbound()) lookup.put(mapping.getKey(), mapping);
            }
            if (!lookup.getAll(input).contains(KEYBINDS[i])) return;
            ClientPacketDistributor.sendToServer(new SpawnerPresetKeybindPayload(
                    i + 1, mc.level.dimension().location(), hit.getBlockPos()));
            return;
        }
    }
}
