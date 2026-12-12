package net.goui.cosmicminimap;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PartyPositionsTest {
    @Test void boundedPartyMessages() {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            var dot = new PartyPositions.Dot(UUID.randomUUID(), true, 1.5, -5, -38.5);
            var update = new PartyPositions(37, "cosmicdungeon:instance_4", List.of(dot));
            PartyPositions.CODEC.encode(buffer, update);
            assertEquals(update, PartyPositions.CODEC.decode(buffer));
            assertEquals(0,buffer.readableBytes());
            assertThrows(IllegalArgumentException.class, () -> new PartyPositions(37,"x",List.of(dot,dot)));
            assertThrows(IllegalArgumentException.class, () -> new PartyPositions(37,"x",List.of(
                    new PartyPositions.Dot(dot.id(),false,Double.NaN,1,1))));
            buffer.writeVarLong(37);
            buffer.writeUtf("x");
            buffer.writeByte(7);
            assertThrows(DecoderException.class, () -> PartyPositions.CODEC.decode(buffer));
        } finally { buffer.release(); }
    }
}
