package net.goui.cosmicminimap.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Cached line segments, partitioned by floor and chunk. Interior cells have no fill geometry. */
final class MapScene {
    record Line(double x1, double y1, double z1, double x2, double y2, double z2) {}
    private final Map<Integer, Map<Long, TileSection>> floors = new HashMap<>();
    double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
    double minV = Double.POSITIVE_INFINITY, maxV = Double.NEGATIVE_INFINITY;

    private record Section(int x, int y, int z) {}
    private static long chunkKey(int x, int z) { return ((long)x << 32) | Integer.toUnsignedLong(z); }

    void put(int x, int y, int z, byte flags) {
        int columnX = x >> 4, columnZ = z >> 4;
        var floor = floors.computeIfAbsent(y, ignored -> new HashMap<>());
        var tiles = floor.computeIfAbsent(chunkKey(columnX,columnZ),
                ignored -> new TileSection(new Section(columnX,y,columnZ)));
        tiles.set(x & 15, z & 15, flags);
        minX = Math.min(minX, x);
        maxX = Math.max(maxX, x + 1);
        minV = Math.min(minV, MapProjection.vertical(z, y + 1));
        maxV = Math.max(maxV, MapProjection.vertical(z + 1, y));
    }

    void visit(MapProjection view, int currentY, boolean current, Consumer<Line> painter) {
        for (var entry : floors.entrySet()) {
            int y = entry.getKey();
            if ((y == currentY) != current) continue;
            var floor = entry.getValue();
            int x0 = view.minChunkX(), x1 = view.maxChunkX();
            int z0 = view.minChunkZ(y), z1 = view.maxChunkZ(y);
            if ((long)(x1 - x0 + 1) * (z1 - z0 + 1) > floor.size()) {
                for (var section : floor.values())
                    if (section.id.x >= x0 && section.id.x <= x1 && section.id.z >= z0 && section.id.z <= z1)
                        section.lines().forEach(painter);
            } else {
                for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
                    var section = floor.get(chunkKey(x, z));
                    if (section != null) section.lines().forEach(painter);
                }
            }
        }
    }

    private static final class TileSection {
        final Section id;
        final byte[] flags = new byte[256];
        List<Line> cached;
        TileSection(Section id) { this.id = id; }
        void set(int x, int z, byte value) {
            int index = x + 16*z;
            if (flags[index] != value) { flags[index] = value; cached = null; }
        }
        boolean edge(int x, int z, int bit) {
            return x >= 0 && z >= 0 && x < 16 && z < 16 && (flags[x + 16*z] & bit) != 0;
        }
        List<Line> lines() {
            if (cached != null) return cached;
            var lines = new ArrayList<Line>();
            int ox = id.x << 4, oz = id.z << 4, y = id.y;
            // Merge collinear edges, including opposite sides of two visited cells.
            for (int row = 0; row <= 16; row++) {
                int h = -1, v = -1;
                for (int i = 0; i <= 16; i++) {
                    boolean horizontal = edge(i,row,1) || edge(i,row-1,4);
                    boolean vertical = edge(row,i,8) || edge(row-1,i,2);
                    if (horizontal) { if (h < 0) h = i; }
                    else if (h >= 0) { lines.add(new Line(ox+h,y,oz+row,ox+i,y,oz+row)); h = -1; }
                    if (vertical) { if (v < 0) v = i; }
                    else if (v >= 0) { lines.add(new Line(ox+row,y,oz+v,ox+row,y,oz+i)); v = -1; }
                }
            }
            for (int i = 0; i < 256; i++) {
                int up = (flags[i] & 0xff) >> 4;
                if (up > 0) stairs(lines, ox+(i&15), y, oz+(i>>4), up);
            }
            cached = List.copyOf(lines);
            return cached;
        }
        private static void stairs(List<Line> lines,int x,int y,int z,int up) {
            double dx = up == 2 ? 1 : up == 4 ? -1 : 0;
            double dz = up == 3 ? 1 : up == 1 ? -1 : 0;
            double startX = x + .5 - dx*.5, startZ = z + .5 - dz*.5;
            for (double side : new double[]{-.4,.4}) {
                double sx = startX + dz*side, sz = startZ - dx*side;
                lines.add(new Line(sx,y-1,sz,sx+dx,y,sz+dz));
            }
            for (double t : new double[]{0,.5,1}) {
                double cx = startX+dx*t, cz=startZ+dz*t;
                lines.add(new Line(cx-dz*.4,y-1+t,cz+dx*.4,cx+dz*.4,y-1+t,cz-dx*.4));
            }
        }
    }
}
