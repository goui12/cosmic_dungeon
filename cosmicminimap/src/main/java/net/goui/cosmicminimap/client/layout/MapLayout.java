package net.goui.cosmicminimap.client.layout;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.goui.cosmicdungeon.client.screen.skills.SharedInventoryLayout.Rect;

/** Scaled GUI coordinates throughout. Touching edges are legal and need no extra margin. */
final class MapLayout {
    record Panels(Rect map, Rect group, Rect skills) {}
    record Handle(int x, int y) {
        boolean move() { return x == 0 && y == 0; }
    }
    private MapLayout() {}

    static Handle hit(Rect map, double x, double y, double grip) {
        if (x < map.x() - grip || x > map.right() + grip || y < map.y() - grip || y > map.bottom() + grip) return null;
        int horizontal = Math.abs(x - map.x()) <= grip ? -1 : Math.abs(x - map.right()) <= grip ? 1 : 0;
        int vertical = Math.abs(y - map.y()) <= grip ? -1 : Math.abs(y - map.bottom()) <= grip ? 1 : 0;
        return new Handle(horizontal, vertical);
    }

    static Rect drag(Rect base, Handle handle, int dx, int dy, int w, int h) {
        if (handle.move()) return at(base, Math.clamp(base.x() + dx, 0, w - base.width()),
                Math.clamp(base.y() + dy, 0, h - base.height()));
        int minW = Math.min(24, w), minH = Math.min(24, h);
        int left = handle.x() < 0 ? Math.clamp(base.x() + dx, 0, base.right() - minW) : base.x();
        int right = handle.x() > 0 ? Math.clamp(base.right() + dx, base.x() + minW, w) : base.right();
        int top = handle.y() < 0 ? Math.clamp(base.y() + dy, 0, base.bottom() - minH) : base.y();
        int bottom = handle.y() > 0 ? Math.clamp(base.bottom() + dy, base.y() + minH, h) : base.bottom();
        return new Rect(left, top, right - left, bottom - top);
    }

    static Rect at(Rect r, int x, int y) { return new Rect(x,y,r.width(),r.height()); }
    static boolean overlaps(Rect a, Rect b) {
        return a.width() > 0 && a.height() > 0 && b.width() > 0 && b.height() > 0 && a.intersects(b);
    }

    // A closest legal translation touches an obstacle edge, a screen edge, or the desired axis.
    private static Set<Integer> axes(int desired, int size, int limit, List<Rect> obstacles, boolean horizontal) {
        Set<Integer> values = new LinkedHashSet<>();
        values.add(Math.clamp(desired, 0, limit - size));
        values.add(0);
        values.add(limit - size);
        for (var obstacle : obstacles) {
            if (obstacle.width() == 0 || obstacle.height() == 0) continue;
            int before = (horizontal ? obstacle.x() : obstacle.y()) - size;
            int after = horizontal ? obstacle.right() : obstacle.bottom();
            if (before >= 0 && before <= limit-size) values.add(before);
            if (after >= 0 && after <= limit-size) values.add(after);
        }
        return values;
    }

    static Rect nearest(Rect base, int w, int h, List<Rect> obstacles) {
        if (base.width() > w || base.height() > h) return null;
        if (base.x() >= 0 && base.y() >= 0 && base.right() <= w && base.bottom() <= h
                && obstacles.stream().noneMatch(r -> overlaps(base,r))) return base;
        var xs = axes(base.x(), base.width(), w, obstacles, true);
        var ys = axes(base.y(), base.height(), h, obstacles, false);
        Rect best = null;
        long score = Long.MAX_VALUE;
        for (int x : xs) for (int y : ys) {
            var candidate = at(base, x, y);
            long d = distance(base,candidate);
            if (d >= score || obstacles.stream().anyMatch(r -> overlaps(candidate, r))) continue;
            if (d == 0) return candidate;
            best = candidate; score = d;
        }
        return best;
    }

    private static long distance(Rect a, Rect b) {
        long dx = a.x() - b.x(), dy = a.y() - b.y();
        return dx*dx + dy*dy;
    }

    static Panels fit(Rect map, Rect group, Rect skills, Rect palette, int w, int h) {
        if (group.width() > w || group.height() > h || skills.width() > w || skills.height() > h) return null;
        var bestGroup = nearest(group, w, h, List.of(map));
        if (bestGroup == null) return null;
        var bestSkills = nearest(skills, w, h, List.of(map, bestGroup, palette));
        var best = bestSkills == null ? null : new Panels(map, bestGroup, bestSkills);
        if (best != null && (!overlaps(group, map) || bestSkills.equals(skills))) return best;
        long score = best == null ? Long.MAX_VALUE : distance(group,bestGroup) + distance(skills,bestSkills);
        // If both move, test contacts with the map, original panel, and the skill panel's
        // legal edges. This also finds a joint fit when the closest group location blocks Skills.
        var obstacles = List.of(map, skills, palette);
        var xs = axes(group.x(), group.width(), w, obstacles, true);
        var ys = axes(group.y(), group.height(), h, obstacles, false);
        addContactAxes(xs, axes(skills.x(),skills.width(),w,List.of(map,palette),true), group.width(),skills.width(),w);
        addContactAxes(ys, axes(skills.y(),skills.height(),h,List.of(map,palette),false), group.height(),skills.height(),h);
        addMidpoints(xs, group.x(), skills.x(), group.width(), skills.width(), w);
        addMidpoints(ys, group.y(), skills.y(), group.height(), skills.height(), h);
        for (int x : xs) for (int y : ys) {
            var candidate = at(group,x,y);
            long moved = distance(group,candidate);
            if (moved >= score || overlaps(candidate,map)) continue;
            var other = nearest(skills,w,h,List.of(map,candidate,palette));
            if (other != null && moved + distance(skills,other) < score) {
                score = moved + distance(skills,other);
                best = new Panels(map,candidate,other);
            }
        }
        return best;
    }

    private static void addContactAxes(Set<Integer> coordinates, Set<Integer> edges, int size, int other, int limit) {
        for (int edge : edges) {
            coordinates.add(Math.clamp(edge - size, 0, limit - size));
            coordinates.add(Math.clamp(edge + other, 0, limit - size));
        }
    }

    private static void addMidpoints(Set<Integer> coordinates, int a, int b, int size, int other, int limit) {
        for (int displacement : new int[]{-size,other}) {
            int middle = Math.floorDiv(a + b + displacement, 2);
            coordinates.add(Math.clamp(middle,0,limit-size));
            coordinates.add(Math.clamp(middle+1,0,limit-size));
        }
    }
}
