package net.goui.cosmicminimap.discovery;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Pure bounds and projection-independent rules shared by both sides. */
public final class SurveyMath {
    public static final int RANGE = 16;
    public static final int NORTH = 1, EAST = 2, SOUTH = 4, WEST = 8;
    public record Column(int x, int z) {}
    static final List<Column> COLUMNS;

    static {
        var columns = new ArrayList<Column>();
        for (int z = -RANGE; z <= RANGE; z++)
            for (int x = -RANGE; x <= RANGE; x++)
                if (x * x + z * z <= (RANGE + 1) * (RANGE + 1)) columns.add(new Column(x, z));
        columns.sort(Comparator.comparingInt(c -> c.x * c.x + c.z * c.z));
        COLUMNS = List.copyOf(columns);
    }
    private SurveyMath() {}

    /** Broad 120-degree view cone. Within the player's own square the ground remains discoverable. */
    static boolean inSight(double dx, double dy, double dz, double fx, double fy, double fz, boolean underfoot) {
        double distance = dx * dx + dy * dy + dz * dz;
        double dot = dx * fx + dy * fy + dz * fz;
        return distance <= RANGE * RANGE && (underfoot || dot >= 0 && dot * dot >= distance * 0.25);
    }

    public static int landing(int previous, int footY, boolean stairs, boolean grounded) {
        return previous == Integer.MIN_VALUE || grounded && !stairs ? footY : previous;
    }
}
