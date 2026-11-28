package net.goui.cosmicdungeon.client.screen.settings;

import net.goui.cosmicdungeon.client.SpawnerHudClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public final class CosmicDungeonOptionsScreen extends Screen {
    private final Screen parent;

    public CosmicDungeonOptionsScreen(Screen parent) {
        super(Component.literal("Cosmic Dungeon Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int y = Math.max(42, this.height / 2 - 46);
        addRenderableWidget(Button.builder(Component.literal("Cosmic Spawner HUD"), b ->
                Minecraft.getInstance().setScreen(new CosmicSpawnerHudOptionsScreen(this)))
                .bounds(centerX - 100, y, 200, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Reset Skill Panel UI"), b ->
                net.goui.cosmicdungeon.client.screen.skills.SkillsPanelClient.resetLayout())
                .bounds(centerX - 100, y + 24, 200, 20).build());
        var group = net.goui.cosmicdungeon.client.screen.GroupSkillPreferences.client();
        addRenderableWidget(net.minecraft.client.gui.components.CycleButton.onOffBuilder(group.defaultCollapsed())
                .create(centerX - 100, y + 48, 200, 20, Component.literal("Default collapse skills"),
                        (button, value) -> group.setDefaultCollapsed(value)));
        addRenderableWidget(Button.builder(tutorialsLabel(), button -> {
            SpawnerHudClientConfig.TUTORIALS_ENABLED.set(!SpawnerHudClientConfig.TUTORIALS_ENABLED.get());
            SpawnerHudClientConfig.save();
            button.setMessage(tutorialsLabel());
        }).bounds(centerX - 100, y + 72, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(centerX - 100, this.height - 28, 200, 20)
                .build());
    }

    private static Component tutorialsLabel() {
        return Component.translatable(SpawnerHudClientConfig.TUTORIALS_ENABLED.get()
                ? "options.cosmicdungeon.tutorials.enabled" : "options.cosmicdungeon.tutorials.disabled");
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFFFF);
        if (this.height >= 210) {
            graphics.drawCenteredString(this.font, Component.literal("Client display preferences"), this.width / 2, 42, 0xFFAAAAAA);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
