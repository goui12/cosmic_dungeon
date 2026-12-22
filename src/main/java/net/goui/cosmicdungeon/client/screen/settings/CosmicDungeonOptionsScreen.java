package net.goui.cosmicdungeon.client.screen.settings;

import net.goui.cosmicdungeon.client.SpawnerHudClientConfig;
import net.goui.cosmicdungeon.region.client.RegionRecorder;
import net.minecraft.client.Minecraft;
import net.goui.cosmicdungeon.console.client.ConsoleClient;
import net.goui.cosmicdungeon.console.client.MobAuras;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public final class CosmicDungeonOptionsScreen extends Screen {
    private final Screen parent;
    private boolean showRegion, hasConsole;
    private int firstRow;

    public CosmicDungeonOptionsScreen(Screen parent) {
        super(Component.literal("Cosmic Dungeon Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        boolean hasMap = MinimapSettingsEntry.available();
        showRegion = RegionRecorder.authorized();
        hasConsole = ConsoleClient.available();
        int rows = (hasMap ? 6 : 5) + (showRegion ? 1 : 0);
        int spacing = Math.min(24, Math.max(20, (height - 76) / rows));
        int y = Math.min(Math.max(28, (height - rows * spacing) / 2), height - 34 - rows * spacing);
        firstRow = y;
        addRenderableWidget(Button.builder(Component.literal("Cosmic Spawner HUD"), b ->
                Minecraft.getInstance().setScreen(new CosmicSpawnerHudOptionsScreen(this)))
                .bounds(centerX - 100, y, 200, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Reset Skill Panel UI"), b ->
                net.goui.cosmicdungeon.client.screen.skills.SkillsPanelClient.resetLayout())
                .bounds(centerX - 100, y + spacing, 200, 20).build());
        var group = net.goui.cosmicdungeon.client.screen.GroupSkillPreferences.client();
        addRenderableWidget(net.minecraft.client.gui.components.CycleButton.onOffBuilder(group.defaultCollapsed())
                .create(centerX - 100, y + 2 * spacing, 200, 20, Component.literal("Default collapse skills"),
                        (button, value) -> group.setDefaultCollapsed(value)));
        addRenderableWidget(Button.builder(tutorialsLabel(), button -> {
            SpawnerHudClientConfig.TUTORIALS_ENABLED.set(!SpawnerHudClientConfig.TUTORIALS_ENABLED.get());
            SpawnerHudClientConfig.save();
            button.setMessage(tutorialsLabel());
        }).bounds(centerX - 100, y + 3 * spacing, 200, 20).build());
        if (hasMap) {
            addRenderableWidget(Button.builder(Component.literal("Cosmic Minimap"), button ->
                    MinimapSettingsEntry.open(this)).bounds(centerX - 100, y + 4 * spacing, 200, 20).build());
        }
        int consoleRow = y + (hasMap ? 5 : 4) * spacing;
        if (hasConsole) {
            addRenderableWidget(Button.builder(Component.literal("New Console"), b -> ConsoleClient.open())
                    .bounds(centerX - 100, consoleRow, 86, 20)
                    .tooltip(Tooltip.create(Component.literal("Open a desktop window. The gear sets feeds, appearance, text rules and the window name. Disabling consoles in Console Settings stops the shared helper and all console feeds."))).build());
            addRenderableWidget(Button.builder(Component.literal("Console Settings"), b -> ConsoleClient.settings(this))
                    .bounds(centerX - 10, consoleRow, 110, 20)
                    .tooltip(Tooltip.create(Component.literal("Slower PC? Low cuts console refresh and history limits by 80%. Off removes the console helper. Disable mob auras to remove all extra aura particles. FPS impact varies."))).build());
        } else {
            addRenderableWidget(Button.builder(auraLabel(), button -> {
                boolean saved = MobAuras.toggle();
                button.setMessage(saved ? auraLabel() : Component.literal("Aura change applies this session"));
            }).bounds(centerX - 100, consoleRow, 200, 20)
                    .tooltip(Tooltip.create(Component.literal("Turn off extra spawner mob particles on this PC. Other effects stay visible."))).build());
        }
        if (showRegion) {
            addRenderableWidget(Button.builder(Component.literal("Region Look"), button -> {
                if (RegionRecorder.authorized()) minecraft.setScreen(new RegionLookOptionsScreen(this));
            }).bounds(centerX - 100, y + (rows - 1) * spacing, 200, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(centerX - 100, this.height - 28, 200, 20)
                .build());
    }

    @Override public void tick() {
        if (showRegion != RegionRecorder.authorized() || hasConsole != ConsoleClient.available()) rebuildWidgets();
    }

    private static Component auraLabel() {
        return Component.literal("Spawner mob auras: " + (MobAuras.enabled() ? "On" : "Off"));
    }

    private static Component tutorialsLabel() {
        return Component.translatable(SpawnerHudClientConfig.TUTORIALS_ENABLED.get()
                ? "options.cosmicdungeon.tutorials.enabled" : "options.cosmicdungeon.tutorials.disabled");
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.drawCenteredString(this.font, this.title, this.width / 2, Math.min(20, firstRow - 14), 0xFFFFFFFF);
        if (firstRow >= 56) {
            graphics.drawCenteredString(this.font, Component.literal("Client display preferences"), this.width / 2, 42, 0xFFAAAAAA);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
