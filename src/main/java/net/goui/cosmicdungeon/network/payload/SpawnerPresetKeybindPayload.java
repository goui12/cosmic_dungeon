package net.goui.cosmicdungeon.network.payload;

import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SpawnerPresetKeybindPayload(int slot, ResourceLocation dimension, BlockPos target) implements CustomPacketPayload {
    public static final Type<SpawnerPresetKeybindPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "spawner_preset_keybind"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpawnerPresetKeybindPayload> STREAM_CODEC =
            StreamCodec.of((buffer, value) -> {
                buffer.writeVarInt(value.slot());
                buffer.writeResourceLocation(value.dimension());
                buffer.writeBlockPos(value.target());
            }, buffer -> new SpawnerPresetKeybindPayload(buffer.readVarInt(), buffer.readResourceLocation(), buffer.readBlockPos()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
