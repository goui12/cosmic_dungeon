package net.goui.cosmicdungeon.region;

import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.goui.cosmicdungeon.network.RegionRecordingPayloads.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegionBoundsTest {
    @Test void stationaryMinimumDoesNotInflateLaterVerticalTravel() {
        var start = RegionBounds.start(new BlockPos(-10, 80, -40));
        assertEquals("1 × 2 × 1", start.padded(319).dimensions());
        var moved = start.visit(new BlockPos(-10,80,-49)).visit(new BlockPos(-1,80,-49)).visit(new BlockPos(-1,89,-49));
        assertEquals("10 × 10 × 10", moved.padded(319).dimensions());
        assertSame(moved, moved.visit(start.min()));
        assertEquals("1 × 10 × 1", start.visit(start.min().below(9)).padded(319).dimensions());
        assertEquals("1 × 2 × 1", RegionBounds.start(new BlockPos(0,319,0)).padded(319).dimensions());
    }
    @Test void lagSizedStepAndConcurrentPathsKeepAllExtrema() {
        var mutable = new BlockPos.MutableBlockPos(-3, 2, -10);
        var first = RegionBounds.start(mutable);
        mutable.set(1024, 2, 500);
        var other = RegionBounds.start(mutable);
        var union = first.visit(mutable);
        mutable.set(1, 17, -1200);
        assertEquals(new BlockPos(-3,2,-10), first.min());
        assertEquals("1028 × 2 × 511", union.padded(319).dimensions());
        assertEquals("1 × 2 × 1", other.padded(319).dimensions());
        assertEquals("1028 × 16 × 1701", union.visit(mutable).padded(319).dimensions());
    }
    @Test void rejectFlatOrReversedSubmissionsAndDuplicateNames() {
        var a = new BlockPos(3,5,-2);
        assertFalse(new RegionBounds(a,a).valid());
        assertFalse(new RegionBounds(a,a.above().west()).valid());
        assertTrue(new RegionBounds(a,a.above()).valid());
        for (String name : new String[]{"", "x y", "../abc", "x".repeat(65)}) assertFalse(RegionBounds.validName(name));
        assertTrue(RegionBounds.validName("SpiderRoom"));
        var data = new RegionRegistryData();
        assertTrue(data.create("SpiderRoom","minecraft:overworld",a,a.above()));
        assertFalse(data.create("SpiderRoom","minecraft:overworld",a,a.above(20)));
        assertEquals(a.above(), data.get("SpiderRoom").orElseThrow().max());
    }
    @Test void stopRequiresLiveOwnerCurrentTeleportGrantAndDimension() {
        var dim = Level.OVERWORLD.location();
        var grant = new Access(UUID.randomUUID(), dim);
        var request = new Submit(grant.session(), dim, "Hall", RegionBounds.start(BlockPos.ZERO).padded(319));
        assertTrue(RegionRecordServer.accepts(grant, request, true, true, dim));
        assertFalse(RegionRecordServer.accepts(grant, request, false, true, dim));
        assertFalse(RegionRecordServer.accepts(grant, request, true, false, dim));
        assertFalse(RegionRecordServer.accepts(null, request, true, true, dim));
        assertFalse(RegionRecordServer.accepts(new Access(UUID.randomUUID(), dim), request, true, true, dim));
        assertFalse(RegionRecordServer.accepts(grant, request, true, true, Level.NETHER.location()));
    }

    @Test void submitCarriesInclusiveExtremaNameDimensionAndSession() {
        var raw = Unpooled.buffer();
        try {
            var buf = new RegistryFriendlyByteBuf(raw, RegistryAccess.EMPTY);
            var request = new Submit(UUID.randomUUID(), Level.OVERWORLD.location(), "SpiderRoom",
                    new RegionBounds(new BlockPos(-128,-64,-8), new BlockPos(128,319,8)));
            Submit.CODEC.encode(buf, request);
            assertEquals(request, Submit.CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally { raw.release(); }
    }

    @Test void bothGenerationsOfPhysicalRunsRejectCreationWhileTemplatesRemainEditable() {
        assertTrue(RegionAuthoring.temporary("cosmicdungeon:dungeon_instance_01"));
        assertTrue(RegionAuthoring.temporary("cosmicdungeon:dungeon_instance_03_run_35_nether"));
        assertFalse(RegionAuthoring.temporary("cosmicdungeon:dungeon_1"));
        assertFalse(RegionAuthoring.temporary("minecraft:overworld"));
    }
}
