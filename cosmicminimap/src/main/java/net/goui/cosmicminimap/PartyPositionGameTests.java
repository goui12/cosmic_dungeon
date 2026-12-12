package net.goui.cosmicminimap;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData;
import net.goui.cosmicdungeon.entity.ModEntities;
import net.goui.cosmicdungeon.mercenary.MercenaryContract;
import net.goui.cosmicdungeon.mercenary.MercenaryEntity;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;

public final class PartyPositionGameTests {
    private PartyPositionGameTests() {}
    public static void roster(GameTestHelper h) {
        var level = h.getLevel();
        var dim = level.dimension().location().toString();
        var viewer = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "Viewer"));
        var member = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "Member"));
        var other = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "Other"));
        var hire = new MercenaryEntity(ModEntities.MERCENARY.get(),level);
        try {
            Map<UUID,ServerPlayer> online = Map.of(viewer.getUUID(), viewer, member.getUUID(), member, other.getUUID(), other);
            var contract = new MercenaryContract(UUID.randomUUID(),viewer.getUUID(),"dragoon",2,50);
            hire.initialize(42,contract);
            var context = new MapContext(42,"dungeon_1",dim,"cosmicdungeon:dungeon_1");
            var run = new DungeonRunRegistryData.RunRecord(42,"dungeon_1",dim,0,List.of(dim),1,"ACTIVE","",0,
                    List.of(viewer.getUUID(),member.getUUID()),List.of(),List.of()).withMercenaries(List.of(contract));
            var dots = PartyPositions.snapshot(viewer,context,run,online::get,id -> hire);
            h.assertTrue(dots.equals(List.of(PartyPositions.Dot.of(member),PartyPositions.Dot.of(hire))),
                    Component.literal("Only the other member and the live hire appear"));
            var old = new MapContext(41,"dungeon_1",dim,"cosmicdungeon:dungeon_1");
            h.assertTrue(PartyPositions.snapshot(viewer,old,run,online::get,id -> hire).isEmpty()
                    && PartyPositions.snapshot(other,context,run,online::get,id -> hire).isEmpty(),
                    Component.literal("Stale runs and outsiders have no markers"));
            hire.discard();
            h.assertTrue(PartyPositions.snapshot(viewer,context,run,id -> null,id -> hire).isEmpty(),
                    Component.literal("Offline player and removed hire disappear"));
        } finally {
            hire.discard();viewer.discard();member.discard();other.discard();
        }
        h.succeed();
    }
}
