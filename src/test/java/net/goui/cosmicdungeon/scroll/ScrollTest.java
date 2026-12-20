package net.goui.cosmicdungeon.scroll;

import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.goui.cosmicdungeon.block.entity.SpawnerLootStack;
import net.goui.cosmicdungeon.item.ModItems;
import net.goui.cosmicdungeon.scroll.ScrollSession.Decision;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ScrollTest {
    private static RegistryAccess registries() {
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    @Test void writtenLootRetainsNameBlankLinesUnicodeAndIndependentCopies() {
        var stack = new ItemStack(ModItems.SCROLL.get());
        assertEquals(1, stack.getMaxStackSize());
        assertEquals(new ScrollContent("", ""), ScrollContent.read(stack));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("unrelated", 7));
        var first = new ScrollContent("The sealed gate", "Head north.\n\n⚔ Take the stairs.\n".repeat(150));
        first.write(stack);
        var template = SpawnerLootStack.encode(stack, registries());
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        var dropped = SpawnerLootStack.resolve(key, template, registries());
        assertEquals(first, ScrollContent.read(dropped));
        assertEquals(first.title(), dropped.getHoverName().getString());
        var revised = new ScrollContent("New name", "Revised.");
        revised.write(dropped);
        assertEquals(revised, ScrollContent.read(dropped));
        assertEquals(7, dropped.get(DataComponents.CUSTOM_DATA).copyTag().getIntOr("unrelated", 0));
        assertEquals(first, ScrollContent.read(stack));
        assertEquals(first, ScrollContent.read(SpawnerLootStack.resolve(key, template, registries())));
        new ScrollContent("", "Untitled").write(dropped);
        assertFalse(dropped.has(DataComponents.CUSTOM_NAME));
    }

    @Test void roleRunHandAndExactItemAllMatter() {
        for (var hand : InteractionHand.values()) {
            for (boolean developer : new boolean[]{false, true}) {
                for (long run : new long[]{0, 43}) {
                    int slot = hand == InteractionHand.MAIN_HAND ? 2 : -1;
                    var item = new ItemStack(ModItems.SCROLL.get());
                    var session = new ScrollSession(UUID.randomUUID(), hand, slot, item, item.copy(),
                            Level.OVERWORLD, run, developer);
                    var done = new ScrollPayloads.Finish(session.token(), false, "", "");
                    var save = new ScrollPayloads.Finish(session.token(), true, "Title", "More text");
                    var stale = new ScrollPayloads.Finish(UUID.randomUUID(), false, "", "");
                    assertEquals(!developer && run > 0, session.disposable());
                    assertEquals(session.disposable() ? Decision.CONSUME : Decision.KEEP,
                            session.resolve(done, item, slot, Level.OVERWORLD, run, developer));
                    assertEquals(developer ? Decision.SAVE : Decision.REJECT,
                            session.resolve(save, item, slot, Level.OVERWORLD, run, developer));
                    assertEquals(Decision.REJECT, session.resolve(done, item.copy(), slot, Level.OVERWORLD, run, developer));
                    assertEquals(Decision.REJECT, session.resolve(done, item, slot + 1, Level.OVERWORLD, run, developer));
                    assertEquals(Decision.REJECT, session.resolve(done, item, slot, Level.NETHER, run, developer));
                    assertEquals(Decision.REJECT, session.resolve(done, item, slot, Level.OVERWORLD, run + 1, developer));
                    assertEquals(Decision.REJECT, session.resolve(done, item, slot, Level.OVERWORLD, run, !developer));
                    assertEquals(Decision.REJECT, session.resolve(stale, item, slot, Level.OVERWORLD, run, developer));
                    new ScrollContent("Replaced", "Changed while open").write(item);
                    assertEquals(Decision.REJECT, session.resolve(done, item, slot, Level.OVERWORLD, run, developer));
                }
            }
        }
    }

    @Test void malformedTextCannotBeReadAsAnEmptyConsumable() {
        var stack = new ItemStack(ModItems.SCROLL.get());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(ScrollContent.KEY, 4));
        assertThrows(IllegalArgumentException.class, () -> ScrollContent.read(stack));
        assertThrows(IllegalArgumentException.class, () -> new ScrollContent("line\nbreak", ""));
        assertThrows(IllegalArgumentException.class, () -> new ScrollContent("", "x".repeat(ScrollContent.TEXT_LIMIT + 1)));
        assertThrows(IllegalArgumentException.class, () -> new ScrollContent("x".repeat(ScrollContent.NAME_LIMIT + 1), ""));
    }

    @Test void maximumTextRoundTripsAndCloseSendsNoBody() {
        var buffer = Unpooled.buffer();
        try {
            var wire = new RegistryFriendlyByteBuf(buffer, registries());
            UUID id = UUID.randomUUID();
            var page = new ScrollPayloads.Open(id, true, false, "界".repeat(ScrollContent.NAME_LIMIT),
                    "漢".repeat(ScrollContent.TEXT_LIMIT));
            ScrollPayloads.Open.CODEC.encode(wire, page);
            assertEquals(page, ScrollPayloads.Open.CODEC.decode(wire));
            var save = new ScrollPayloads.Finish(id, true, page.title(), page.text());
            ScrollPayloads.Finish.CODEC.encode(wire, save);
            assertTrue(buffer.readableBytes() < 32767);
            assertEquals(save, ScrollPayloads.Finish.CODEC.decode(wire));
            ScrollPayloads.Finish.CODEC.encode(wire, new ScrollPayloads.Finish(id, false, "ignored", "ignored"));
            assertEquals(17, buffer.readableBytes());
            assertEquals(new ScrollPayloads.Finish(id, false, "", ""), ScrollPayloads.Finish.CODEC.decode(wire));
            assertFalse(buffer.isReadable());
        } finally { buffer.release(); }
    }
}
