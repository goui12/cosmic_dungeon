package net.goui.cosmicdungeon.client.developer;

import net.minecraft.core.BlockPos;

/** Immutable coordinates shared by render workers for the lifetime of one terrain rebuild. */
public record XraySphere(BlockPos center, int radius) {
    public boolean contains(BlockPos point) {
        return center.distSqr(point) <= radius * radius;
    }
}
