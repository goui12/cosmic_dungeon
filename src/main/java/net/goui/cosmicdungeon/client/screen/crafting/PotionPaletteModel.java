package net.goui.cosmicdungeon.client.screen.crafting;

import java.util.*;
import net.goui.cosmicdungeon.network.PotionCraftPayloads.Entry;
import net.goui.cosmicdungeon.network.PotionCraftPayloads.Material;

/** Every legal server entry has its own row; variants never invent a recipe. */
public final class PotionPaletteModel {
    public enum Variant {
        NORMAL("I", "Normal potency"), STRONG("II", "Stronger potency"), EXTENDED("+", "Extended duration");
        public final String label, description;
        Variant(String label, String description) { this.label = label; this.description = description; }
    }
    private PotionPaletteModel() {}
    public static Variant variant(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        return path.startsWith("strong_") ? Variant.STRONG : path.startsWith("long_") ? Variant.EXTENDED : Variant.NORMAL;
    }
    public static String family(String id) {
        int start = id.indexOf(':') + 1;
        return switch (variant(id)) {
            case STRONG -> id.substring(0, start) + id.substring(start + 7);
            case EXTENDED -> id.substring(0, start) + id.substring(start + 5);
            default -> id;
        };
    }
    public static List<Entry> visible(List<Entry> entries) {
        return visible(entries, Set.of());
    }
    public static List<Entry> visible(List<Entry> entries, Set<String> favorites) {
        return entries.stream().sorted(Comparator.comparing((Entry e) -> !favorites.contains(PotionFavorites.key(e.targetId())))
                .thenComparing(e -> count(e) == 0).thenComparing(e -> family(e.targetId()))
                .thenComparing(e -> variant(e.targetId())).thenComparing(Entry::targetId)).toList();
    }
    public static String variantLabel(Entry entry) {
        var vitality=net.goui.cosmicdungeon.playerclass.theurgist.VitalityPotions.target(entry.targetId());
        if(vitality.isPresent())return "+"+vitality.orElseThrow().percent()+"% Max Health";
        return switch (variant(entry.targetId())) {
            case NORMAL -> "Normal";
            case STRONG -> "Strong / II";
            case EXTENDED -> "Extended";
        };
    }
    public static int count(Entry entry) { return entry.own() > 0 ? entry.own() : entry.shared(); }
    public static int color(Entry entry) { return entry.own() > 0 ? 0xFFFFFFFF : entry.shared() > 0 ? 0xFF66B6FF : 0xFFFF717D; }
    public static int background(Entry entry) { return entry.own() > 0 ? 0xFF294733 : entry.shared() > 0 ? 0xFF293F56 : 0xFF875768; }
    public static int materialColor(Material material) {
        if (material.own() >= material.needed()) return 0xFF77FF69;
        if (material.shared() >= material.needed()) return 0xFF73CFFF;
        return material.own() > 0 ? 0xFFFFDB66 : 0xFFFF707A;
    }
    public static String source(Entry entry) {
        return entry.own() > 0 ? "This item can be crafted using materials in your own inventory."
                : entry.shared() > 0 ? "This item can be crafted using group shared materials in other players' inventories."
                : "Missing materials or brewing fuel. A red 0 cannot be crafted.";
    }
    public static String snapshotStatus(boolean pending) {
        return pending ? "Quote updating: these are previous snapshot quantities. Waiting for the server."
                : "Availability is a snapshot, not a reservation. The server rechecks the route and all debits when you click.";
    }
    /** Word wrap with code-point-safe fallback for long translated names, using the actual font's width. */
    public static List<String> wrap(String text, int width, java.util.function.ToIntFunction<String> measure) {
        Objects.requireNonNull(text); Objects.requireNonNull(measure);
        if (width < 1) throw new IllegalArgumentException("Tooltip width");
        var lines = new ArrayList<String>();
        for (String paragraph : text.split("\n", -1)) {
            String remaining = paragraph.strip();
            if (remaining.isEmpty()) { lines.add(""); continue; }
            while (!remaining.isEmpty()) {
                int end = 0, space = -1;
                while (end < remaining.length()) {
                    int next = end + Character.charCount(remaining.codePointAt(end));
                    if (measure.applyAsInt(remaining.substring(0, next)) > width && end > 0) break;
                    if (Character.isWhitespace(remaining.codePointAt(end))) space = end;
                    end = next;
                    if (measure.applyAsInt(remaining.substring(0, end)) > width) break;
                }
                if (end < remaining.length() && space > 0) end = space;
                lines.add(remaining.substring(0, end).stripTrailing());
                remaining = remaining.substring(end).stripLeading();
            }
        }
        return List.copyOf(lines);
    }

}
