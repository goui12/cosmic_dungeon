package net.goui.cosmicdungeon.client.screen.spawner;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

/** One persistent native edit box. Changing text updates the existing result buttons in place. */
final class SpawnerLootItemScreen extends SpawnerEditorChildScreen {
    private record Choice(ItemStack stack, String name, String identity, String terms) {}
    private final Consumer<ItemStack> selected;
    private final List<Choice> catalog = new ArrayList<>();
    private final List<Button> tiles = new ArrayList<>();
    private List<Choice> matches = List.of();
    private String query = "";
    private int page;
    private Button previous, next;

    SpawnerLootItemScreen(SpawnerEditorScreen owner, Screen back, Consumer<ItemStack> selected) {
        super("Choose a loot item", owner, back);
        this.selected = selected;
    }

    private void buildCatalog() {
        var flags = minecraft.level.enabledFeatures();
        for (var item : BuiltInRegistries.ITEM) {
            if (SpawnerLootChoices.BOTTLES.contains(item)) continue;
            var stack = new ItemStack(item);
            if (stack.isEmpty()) continue;
            String name = stack.getHoverName().getString();
            catalog.add(new Choice(stack, name, BuiltInRegistries.ITEM.getKey(item).toString(), name));
        }
        // Use the live registry, including all Cosmic Dungeon ranks independently of player recipes.
        minecraft.level.registryAccess().lookupOrThrow(Registries.POTION).listElements().forEach(holder -> {
            if (!holder.value().isEnabled(flags)) return;
            String potion = holder.key().location().toString();
            StringBuilder effects = new StringBuilder();
            for (var instance : holder.value().getEffects()) {
                var effect = instance.getEffect().value();
                effects.append(' ').append(effect.getDisplayName().getString())
                        .append(' ').append(BuiltInRegistries.MOB_EFFECT.getKey(effect));
            }
            for (var bottle : SpawnerLootChoices.BOTTLES) {
                if (!bottle.isEnabled(flags)) continue;
                var stack = PotionContents.createItemStack(bottle, holder);
                String name = stack.getHoverName().getString();
                String item = BuiltInRegistries.ITEM.getKey(bottle).toString();
                catalog.add(new Choice(stack, name, item + " / " + potion, name + effects));
            }
        });
        catalog.sort(Comparator.comparing(Choice::name).thenComparing(Choice::identity));
    }

    @Override protected void init() {
        panel = SpawnerEquipmentLayout.fit(width, height).panel();
        if (catalog.isEmpty()) buildCatalog();
        tiles.clear();
        var search = addRenderableWidget(new EditBox(font, x(), panel.y() + 30, w(), 20, Component.literal("Search loot items")));
        search.setMaxLength(100);
        search.setValue(query);
        search.setHint(Component.literal("Search name, effect or ID..."));
        search.setResponder(value -> {
            // EditBox also fires on caret/selection moves. Leave selection, focus and page intact.
            if (value.equals(query)) return;
            query = value;
            page = 0;
            filter();
        });
        int columns = Math.max(1, w() / 22);
        int rows = Math.max(1, (panel.footerY() - panel.y() - 60) / 22);
        for (int i = 0; i < columns * rows; i++) {
            int tile = i;
            tiles.add(addRenderableWidget(Button.builder(Component.empty(), b -> choose(tile))
                    .createNarration(supplier -> {
                        var entry = entry(tile);
                        return Component.literal(entry == null ? "" : entry.name() + " " + entry.identity());
                    })
                    .bounds(x() + i % columns * 22, panel.y() + 55 + i / columns * 22, 20, 20).build()));
        }
        previous = button("<", x(), panel.footerY(), 24, () -> { page--; refresh(); }, "Previous item page");
        next = button(">", x() + 65, panel.footerY(), 24, () -> { page++; refresh(); }, "Next item page");
        button("Cancel", x() + w() - 64, panel.footerY(), 64, this::onClose, "Keep the current row item.");
        filter();
        setInitialFocus(search);
    }

    private void filter() {
        matches = catalog.stream().filter(c -> SpawnerEditorState.matches(query, c.identity(), c.terms())).toList();
        refresh();
    }

    private void refresh() {
        page = SpawnerEditorLayout.page(page, matches.size(), tiles.size());
        previous.active = page > 0;
        next.active = (page + 1) * tiles.size() < matches.size();
        for (int i = 0; i < tiles.size(); i++) tiles.get(i).visible = entry(i) != null;
    }

    private Choice entry(int tile) {
        int index = page * tiles.size() + tile;
        return index < matches.size() ? matches.get(index) : null;
    }

    private void choose(int tile) {
        var choice = entry(tile);
        if (choice == null) return;
        selected.accept(choice.stack().copy());
        minecraft.setScreen(back);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        frame(g, "Choose a loot item / " + matches.size() + " matches");
        g.drawCenteredString(font, Integer.toString(page + 1), x() + 45, panel.footerY() + 6, 0xFFBBBBBB);
        super.render(g, mx, my, delta);
        for (int i = 0; i < tiles.size(); i++) {
            var choice = entry(i);
            if (choice == null) break;
            var button = tiles.get(i);
            g.renderItem(choice.stack(), button.getX() + 2, button.getY() + 2);
            if (button.isMouseOver(mx, my) || (button.isFocused() && minecraft.getLastInputType().isKeyboard())) {
                var lines = new ArrayList<>(getTooltipFromItem(minecraft, choice.stack()));
                lines.add(Component.literal(choice.identity()).withStyle(ChatFormatting.DARK_GRAY));
                g.setTooltipForNextFrame(font, lines, choice.stack().getTooltipImage(), choice.stack(), mx, my);
            }
        }
    }
}
