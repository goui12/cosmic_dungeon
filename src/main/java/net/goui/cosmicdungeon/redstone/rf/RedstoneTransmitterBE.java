package net.goui.cosmicdungeon.redstone.rf;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class RedstoneTransmitterBE extends BlockEntity {
    public static final int MAX_HZ = 1_000_000;
    private int hz = 1;
    private RfBusManager bus;

    public RedstoneTransmitterBE(BlockPos pos, BlockState state) {
        super(ModRfBlockEntities.REDSTONE_TRANSMITTER_BE.get(), pos, state);
    }

    public int getHz() {
        return hz;
    }

    /** Authoritative setter (server-only): persist, update bus, vanilla update, broadcast to clients. */
    public void setHz(ServerLevel level, int newHz) {
        int clamped = Mth.clamp(newHz, 1, MAX_HZ);
        if (clamped == this.hz) return;

        int old = this.hz;
        this.hz = clamped;
        setChanged();

        BlockState st = getBlockState();
        if (bus != null) bus.update(worldPosition, old, 0);
        onPowerChanged(level, st.getValue(RedstoneTransmitterBlock.POWERED));

        // Nudge vanilla client sync (comparators/models watching this BE)
        level.sendBlockUpdated(worldPosition, st, st, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);

        // Broadcast authoritative Hz to all tracking players
        RfNet.broadcastHz(level, this.worldPosition, this.hz);
    }

    void onPowerChanged(ServerLevel level, boolean nowPowered) {
        if (level.getServer().isStopped()) return;
        bus = RfBusManager.get(level);
        bus.update(worldPosition, hz, nowPowered ? getSignalStrength(level) : 0);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            onPowerChanged(serverLevel, getBlockState().getValue(RedstoneTransmitterBlock.POWERED));
        }
    }

    @Override
    public void setRemoved() {
        // Vanilla calls this for both actual removal and clearAllBlockEntities during chunk unload.
        // Only touch the previously registered, level-local bus. Never ask the world for this block.
        if (bus != null) {
            bus.update(worldPosition, hz, 0);
            bus = null;
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Hz", hz);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        int loaded = in.read("Hz", Codec.INT).orElse(hz);
        this.hz = Mth.clamp(loaded, 1, MAX_HZ);
    }

    private int getSignalStrength(ServerLevel level) {
        return Mth.clamp(level.getBestNeighborSignal(worldPosition), 0, 15);
    }
}
