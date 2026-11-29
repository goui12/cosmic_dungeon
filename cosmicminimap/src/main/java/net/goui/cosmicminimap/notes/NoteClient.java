package net.goui.cosmicminimap.notes;

import net.goui.cosmicminimap.client.DrawMapNotesEvent;
import net.goui.cosmicminimap.client.MapClientContextEvent;
import net.goui.cosmicminimap.MapContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@EventBusSubscriber(modid = "cosmicminimap", value = Dist.CLIENT)
public final class NoteClient {
    private static Optional<MapContext> context = Optional.empty();
    private static final Map<String, NoteUpdate.Change> visible = new LinkedHashMap<>();

    private NoteClient() {}

    @SubscribeEvent
    public static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(NoteUpdate.TYPE, (update, ignored) -> {
            if (context.filter(update::matches).isEmpty()) return;
            for (var edit : update.changes()) {
                String key = MapNote.key(edit.name());
                if (edit.text().isEmpty()) visible.remove(key);
                else visible.put(key, edit);
            }
        });
    }

    @SubscribeEvent
    public static void contextChanged(MapClientContextEvent event) {
        context = event.current();
        visible.clear();
    }

    @SubscribeEvent
    public static void draw(DrawMapNotesEvent event) {
        if (visible.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var graphics = event.graphics();
        int mouseX = (int)mc.mouseHandler.getScaledXPos(mc.getWindow());
        int mouseY = (int)mc.mouseHandler.getScaledYPos(mc.getWindow());
        List<Label> labels = new ArrayList<>();
        List<Component> hovered = new ArrayList<>();
        for (var note : visible.values()) {
            int x = (int)Math.round(event.projectX(note.pos().getX() + .5));
            int y = (int)Math.round(event.projectY(note.pos().getZ() + .5, note.pos().getY()));
            if (!event.contains(x - 2, y - 2) || !event.contains(x + 2, y + 2)
                    || !event.contains(x - 2, y + 2) || !event.contains(x + 2, y - 2)) continue;
            graphics.fill(x - 2, y - 2, x + 3, y + 3, 0xFF312221);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, 0xFFFFBB79);
            String text = note.text().orElseThrow();
            Label label = placeLabel(event, mc.font, x, y, text, labels);
            if (label != null) {
                labels.add(label);
                graphics.drawString(mc.font, label.text(), label.x(), label.y(), 0xFFFFDCAD, true);
            }
            if (event.fullscreen() && ((Math.abs(x - mouseX) <= 4 && Math.abs(y - mouseY) <= 4)
                    || (label != null && label.contains(mouseX, mouseY)))) {
                hovered.add(Component.literal(text));
            }
        }
        if (!hovered.isEmpty()) graphics.setComponentTooltipForNextFrame(mc.font, hovered, mouseX, mouseY);
    }

    private record Label(String text, int x, int y, int width, int height) {
        boolean overlaps(Label other) {
            return x < other.x + other.width && other.x < x + width
                    && y < other.y + other.height && other.y < y + height;
        }

        boolean contains(int px, int py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    private static Label placeLabel(DrawMapNotesEvent event, Font font, int markerX, int markerY,
                                    String text, List<Label> labels) {
        int margin = 4;
        int height = font.lineHeight;
        int maxWidth = Math.min(event.width() - 2 * margin, event.fullscreen() ? 220 : 86);
        if (maxWidth <= 0) return null;
        String display = font.plainSubstrByWidth(text, maxWidth);
        int width = font.width(display);
        int left = Math.clamp(markerX + margin, event.x() + margin,
                event.x() + event.width() - margin - width);
        for (int i = 0; i < 7; i++) {
            int y = markerY - height / 2 + ((i % 2 == 0 ? -1 : 1) * ((i + 1) / 2)) * (height + 1);
            if (!event.contains(left, y) || !event.contains(left + width, y)
                    || !event.contains(left, y + height) || !event.contains(left + width, y + height)) continue;
            var label = new Label(display, left, y, width, height);
            if (labels.stream().noneMatch(label::overlaps)) return label;
        }
        return null;
    }
}
