package net.goui.cosmicdungeon.scroll;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Literal text only. Keep the worst-case UTF-8 payload within both loot-template and serverbound limits. */
public record ScrollContent(String title, String text) {
    public static final int NAME_LIMIT = 80, TEXT_LIMIT = 8192;
    static final String KEY = "cosmicdungeon:scroll_text_v1";

    public ScrollContent {
        if (!valid(title, NAME_LIMIT, false) || !valid(text, TEXT_LIMIT, true))
            throw new IllegalArgumentException("Invalid Scroll text.");
    }

    private static boolean valid(String value, int limit, boolean multiline) {
        return value.length() <= limit && value.codePoints().noneMatch(c ->
                (Character.isISOControl(c) && !(multiline && (c == '\n' || c == '\t')))
                || (c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE));
    }

    static ScrollContent read(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var name = stack.get(DataComponents.CUSTOM_NAME);
        String text = data.contains(KEY) ? data.getString(KEY).orElseThrow(
                () -> new IllegalArgumentException("Unreadable Scroll.")) : "";
        return new ScrollContent(name == null ? "" : name.getString(), text);
    }

    void write(ItemStack stack) {
        if (title.isBlank()) stack.remove(DataComponents.CUSTOM_NAME);
        else stack.set(DataComponents.CUSTOM_NAME, Component.literal(title));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(KEY, text));
    }
}
