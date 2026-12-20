package net.goui.cosmicdungeon.block.entity;

/** Living members per origin. A legacy zero now uses the ordinary maximum. */
public final class SpawnerCap {
    public static final int MAX = 10;
    private SpawnerCap() {}
    public static int resolve(boolean boss, int configured) {
        return boss ? 1 : configured <= 0 ? MAX : Math.min(MAX, configured);
    }
    public static void normalize(net.minecraft.nbt.CompoundTag tag) {
        tag.putInt("SpawnerMobCap", resolve(tag.getBooleanOr("BossOneShot", false),
                tag.getIntOr("SpawnerMobCap", MAX)));
    }
}
