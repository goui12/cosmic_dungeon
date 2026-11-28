package net.goui.cosmicdungeon.client.tutorial;

import io.netty.buffer.Unpooled;
import java.util.Optional;
import net.goui.cosmicdungeon.network.TutorialHintsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TutorialHintsTest {
    @Test void fiveBlocksIsInclusiveAndUsesThreeDimensions() {
        Vec3 pad = new Vec3(0.5, 64, 0.5);
        assertTrue(TutorialHintsClient.inRange(pad.add(3, 4, 0), pad));
        assertFalse(TutorialHintsClient.inRange(pad.add(3, 4.001, 0), pad));
        assertTrue(TutorialHintsClient.inRange(pad.add(0, 0, -5), pad));
        assertFalse(TutorialHintsClient.inRange(pad.add(0, 0, -5.001), pad));
    }

    @Test void wirePreservesPhysicalDimensionPersonalPadAndReset() {
        var dimension = ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "instance_2");
        var pad = Optional.of(new BlockPos(-128, -53, 867));
        for (var state : new TutorialHintsPayload[]{TutorialHintsPayload.EMPTY,
                new TutorialHintsPayload(9, dimension, 0, Optional.empty()),
                new TutorialHintsPayload(9, dimension, -1, pad), new TutorialHintsPayload(9, dimension, 6, pad)}) {
            var raw = Unpooled.buffer();
            try {
                TutorialHintsPayload.STREAM_CODEC.encode(raw, state);
                assertEquals(state, TutorialHintsPayload.STREAM_CODEC.decode(raw));
                assertEquals(0, raw.readableBytes());
            } finally {
                raw.release();
            }
        }
        assertThrows(IllegalArgumentException.class, () -> new TutorialHintsPayload(9, dimension, 7, pad));
        assertThrows(IllegalArgumentException.class, () -> new TutorialHintsPayload(0, dimension, 0, pad));
    }
}
