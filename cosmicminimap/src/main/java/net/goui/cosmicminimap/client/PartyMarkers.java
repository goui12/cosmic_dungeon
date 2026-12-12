package net.goui.cosmicminimap.client;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.goui.cosmicminimap.MapContext;

/** Client-thread only. Membership comes entirely from the current server-authorized map session. */
public final class PartyMarkers {
    public record Marker(UUID entityId, boolean mercenary, double x, double y, double z) {
        boolean visible(UUID self, boolean players, boolean mercenaries) {
            return !entityId.equals(self) && (mercenary ? mercenaries : players);
        }
        private boolean valid() {
            return entityId != null && Math.abs(x) <= 30_000_000 && Math.abs(z) <= 30_000_000 && Math.abs(y) <= 30_000_000;
        }
    }

    private static final int MAX_MEMBERS = 64;
    static final long EXPIRY_NANOS = 5_000_000_000L;
    private static MapContext expected;
    private static List<Marker> members = List.of();
    private static long updated;

    private PartyMarkers() {}

    static void reset(MapContext next) {
        expected = next;
        members = List.of();
    }

    /** Supply the whole roster, including an empty list when the last other member leaves. */
    public static void replace(long runId, String dimension, List<Marker> snapshot) {
        replace(runId, dimension, snapshot, System.nanoTime());
    }

    static void replace(long runId, String dimension, List<Marker> snapshot, long now) {
        if (expected == null || expected.runId() != runId || !expected.dimensionId().equals(dimension)) return;
        members = List.of();
        if (snapshot.size() > MAX_MEMBERS || snapshot.isEmpty()) return;
        var seen = new HashSet<UUID>();
        for (var marker : snapshot) {
            if (marker == null || !marker.valid() || !seen.add(marker.entityId())) return;
        }
        members = List.copyOf(snapshot);
        updated = now;
    }

    static List<Marker> current(MapContext context, long now) {
        if (expected == null || !expected.equals(context) || now-updated >= EXPIRY_NANOS) return List.of();
        return members;
    }

    /** Round dots with a dark rim. Clip each scanline to the same mask as map geometry. */
    interface Pixels { void row(int left, int right, int y, int color); }

    static void draw(Marker member, MapProjection projection, Pixels pixels) {
        int x = projection.px(member.x()), y = projection.py(member.z(),member.y());
        if (!projection.contains(x,y)) return;
        int color = member.mercenary() ? 0xFF638BFF : 0xFF36B5FF;
        for (int dy = -2; dy <= 2; dy++) {
            int radius = Math.abs(dy) == 2 ? 1 : 2, sy = y+dy;
            int left = x-radius, right = x+radius;
            while (left <= right && !projection.contains(left,sy)) left++;
            while (left <= right && !projection.contains(right,sy)) right--;
            if (left > right) continue;
            pixels.row(left,right,sy,0xFF071C46);
            if (Math.abs(dy) < 2) {
                int a = Math.max(left,x-1), b = Math.min(right,x+1);
                if (a <= b) pixels.row(a,b,sy,color);
            }
        }
    }
}
