package net.goui.cosmicdungeon.redstone.rf;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Receiver block entity — listens to the RF bus and updates its powered state.
 * Now also broadcasts Hz changes to clients so GUIs stay in sync for all players.
 */
public class RedstoneReceiverBE extends BlockEntity {
    private int hz = 1;
    private RfBusManager bus;

    public RedstoneReceiverBE(BlockPos pos, BlockState state) {
        super(ModRfBlockEntities.REDSTONE_RECEIVER_BE.get(), pos, state);
    }

    public int getHz() {
        return hz;
    }

    /** Authoritative setter (server-only): re-index, persist, update powered, vanilla update, broadcast. */
    public void setHz(ServerLevel level, int newHz) {
        int clamped = Mth.clamp(newHz, 1, RedstoneTransmitterBE.MAX_HZ);
        if (clamped == this.hz) return;

        int old = this.hz;
        this.hz = clamped;
        setChanged();

        if (bus != null) bus.unregisterReceiver(old, worldPosition);
        register(level);

        // Broadcast authoritative Hz to all tracking players
        RfNet.broadcastHz(level, this.worldPosition, this.hz);
    }

    void register(ServerLevel level) {
        if (level.getServer().isStopped()) return;
        bus = RfBusManager.get(level);
        bus.registerReceiver(hz, worldPosition);
        reconcile(level, bus);
    }

    void reconcile(ServerLevel level, RfBusManager source) {
        BlockState state = getBlockState();
        if (source == bus && state.getBlock() instanceof RedstoneReceiverBlock block) {
            block.setPowered(level, worldPosition, state, source.getSignal(hz) > 0);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) register(serverLevel);
    }

    @Override
    public void setRemoved() {
        if (bus != null) {
            bus.unregisterReceiver(hz, worldPosition);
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
        this.hz = Mth.clamp(loaded, 1, RedstoneTransmitterBE.MAX_HZ);
    }
}
