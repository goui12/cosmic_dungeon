package net.goui.cosmicdungeon.region;

import net.minecraft.core.BlockPos;

/** Inclusive feet coordinates. The minimum-height padding is never fed back into the extrema. */
public record RegionBounds(BlockPos min, BlockPos max) {
    public RegionBounds {
        min = min.immutable();
        max = max.immutable();
    }

    public static RegionBounds start(BlockPos feet) { return new RegionBounds(feet, feet); }

    public RegionBounds visit(BlockPos feet) {
        if (contains(feet)) return this;
        return new RegionBounds(new BlockPos(Math.min(min.getX(), feet.getX()), Math.min(min.getY(), feet.getY()),
                Math.min(min.getZ(), feet.getZ())), new BlockPos(Math.max(max.getX(), feet.getX()),
                Math.max(max.getY(), feet.getY()), Math.max(max.getZ(), feet.getZ())));
    }

    public boolean contains(BlockPos pos) {
        return pos.getX() >= min.getX() && pos.getX() <= max.getX() && pos.getY() >= min.getY()
                && pos.getY() <= max.getY() && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
    }

    public RegionBounds padded(int top) {
        if (min.getY() != max.getY()) return this;
        return max.getY() < top ? new RegionBounds(min, max.above()) : new RegionBounds(min.below(), max);
    }

    public boolean valid() { return contains(min) && min.getY() < max.getY(); }

    public String dimensions() {
        return (max.getX() - min.getX() + 1) + " × " + (max.getY() - min.getY() + 1) + " × " + (max.getZ() - min.getZ() + 1);
    }

    public static boolean validName(String name) { return name != null && name.matches("[A-Za-z0-9_.+-]{1,64}"); }
}
