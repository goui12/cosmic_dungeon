package net.goui.cosmicdungeon.client.screen.spawner;

import java.util.*;
import net.goui.cosmicdungeon.block.entity.EncounterSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class SpawnerParticleScreen extends SpawnerEditorChildScreen {
    private String value, error = "";
    SpawnerParticleScreen(SpawnerEditorScreen owner) {
        super("Mob particle", owner, owner);
        value = owner.editorState().traits().encounter().particle();
    }
    private static String example(String id) {
        return id + switch (id) {
            case "minecraft:dust" -> "{color:[1.0,0.2,0.0],scale:1.0}";
            case "minecraft:dust_color_transition" -> "{from_color:[1.0,0.0,0.0],to_color:[0.0,0.0,1.0],scale:1.0}";
            case "minecraft:block","minecraft:block_marker","minecraft:falling_dust","minecraft:dust_pillar",
                 "minecraft:block_crumble" -> "{block_state:\"minecraft:stone\"}";
            case "minecraft:item" -> "{item:{id:\"minecraft:diamond\"}}";
            case "minecraft:entity_effect" -> "{color:16711935}";
            case "minecraft:shriek" -> "{delay:0}";
            case "minecraft:sculk_charge" -> "{roll:0.0}";
            default -> "";
        };
    }
    private void pick() {
        var ids = BuiltInRegistries.PARTICLE_TYPE.keySet().stream().map(ResourceLocation::toString).sorted().toList();
        minecraft.setScreen(new SpawnerChoiceScreen(this, "Choose a particle", ids,
                id -> ResourceLocation.parse(id).getPath().replace('_', ' '), id -> { value = example(id); error = ""; }));
    }
    @Override protected void init() {
        panel = SpawnerEditorLayout.fit(width, height);
        int y = panel.y() + 31;
        button("Choose particle ▾", x(), y, w() - 76, this::pick, "Search registered particle names and IDs.");
        button("None", x() + w() - 72, y, 72, () -> { value = ""; error = ""; rebuildWidgets(); }, "Clear the aura.");
        var field = addRenderableWidget(new EditBox(font, x(), y + 41, w(), 20, Component.literal("Particle with parameters")));
        field.setMaxLength(1024); field.setHint(Component.literal("None")); field.setValue(value);
        field.setTooltip(Tooltip.create(Component.literal("Use /particle syntax. Keep parameters attached to the ID. Some types require block, item, color or destination data.")));
        field.setResponder(v -> { value = v; error = ""; });
        button("Preview", x(), panel.footerY(), 80, () -> save(true), "View the mob and sample this effect in the world.");
        button("Cancel", x() + w() - 134, panel.footerY(), 65, this::onClose, "Discard edits here.");
        button("Done", x() + w() - 65, panel.footerY(), 65, () -> save(false), "Save to the draft for new spawns.");
    }
    private void save(boolean preview) {
        value = value.trim();
        try { EncounterSettings.parse(value, minecraft.level.registryAccess()); }
        catch (IllegalArgumentException bad) { error = bad.getMessage(); return; }
        var state = owner.editorState();
        var traits = state.traits();
        state.traits(traits.withEncounter(traits.encounter().withParticle(value)));
        if (preview) state.tab(SpawnerEditorState.Tab.PREVIEW);
        onClose();
    }
    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        frame(g, "Entity flags / Particle");
        g.drawString(font, "ID and parameters", x(), panel.y() + 58, 0xFFDDE5EB, false);
        g.drawWordWrap(font, Component.literal(error.isEmpty() ? "New spawns emit up to four particles per second within 32 blocks. Clients can turn these off in Performance." : error),
                x(), panel.y() + 103, w(), error.isEmpty() ? 0xFF9FCBDD : 0xFFFF9988);
        super.render(g, mx, my, t);
    }
}
