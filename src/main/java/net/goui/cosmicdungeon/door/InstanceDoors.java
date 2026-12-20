package net.goui.cosmicdungeon.door;

import com.mojang.serialization.Codec;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Level generation opts in once. Persist each chunk's visit with its own block states. */
@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class InstanceDoors {
    public static final String MARKER = "cosmicdungeon_initial_doors_v1";
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CosmicDungeonMod.MOD_ID);
    private static final Supplier<AttachmentType<String>> VISIT = TYPES.register("door_generation",
            () -> AttachmentType.builder(() -> "").serialize(Codec.STRING.fieldOf("generation")).build());
    private static final Map<ServerLevel, Set<LevelChunk>> LEVELS = new WeakHashMap<>();

    private InstanceDoors() {}
    public static void register(IEventBus bus) { TYPES.register(bus); }

    public static void enable(ServerLevel level, boolean preparing) {
        LEVELS.put(level, preparing ? Collections.newSetFromMap(new WeakHashMap<>()) : null);
    }

    @SubscribeEvent
    public static void loaded(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !LEVELS.containsKey(level)) return;
        LevelChunk chunk = event.getChunk();
        Set<LevelChunk> startup = LEVELS.get(level);
        if (startup != null) startup.add(chunk);
        initialize(chunk, level.dimension().location().toString());
    }

    static void initialize(LevelChunk chunk, String generation) {
        if (generation.equals(chunk.getExistingDataOrNull(VISIT))) return;
        closeDoors(chunk);
        chunk.setData(VISIT, generation);
        chunk.markUnsaved();
    }

    /** Called after WorldEdit flushes, while the instance is still inaccessible to players. */
    public static void pasted(ServerLevel level) {
        Set<LevelChunk> startup = LEVELS.get(level);
        if (startup == null) return;
        LEVELS.put(level, null);
        startup.forEach(InstanceDoors::closeDoors);
    }

    private static boolean openOrPowered(BlockState state) {
        return state.getBlock() instanceof DoorBlock
                && (state.getValue(DoorBlock.OPEN) || state.getValue(DoorBlock.POWERED));
    }

    // No neighboring chunk lookup in the load hook. Both halves and both double-door leaves
    // are independent palette entries. Only two properties change, never block type or height.
    static int closeDoors(LevelChunk chunk) {
        int changed = 0;
        for (var section : chunk.getSections()) {
            if (section.hasOnlyAir() || !section.maybeHas(InstanceDoors::openOrPowered)) continue;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState current = section.getBlockState(x, y, z);
                if (!openOrPowered(current)) continue;
                section.setBlockState(x, y, z, current.setValue(DoorBlock.OPEN, false).setValue(DoorBlock.POWERED, false));
                changed++;
            }
        }
        if (changed > 0) chunk.markUnsaved();
        return changed;
    }
}
