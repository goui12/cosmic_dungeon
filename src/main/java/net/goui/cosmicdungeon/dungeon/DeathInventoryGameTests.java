package net.goui.cosmicdungeon.dungeon;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.goui.cosmicdungeon.dungeon.d1.D1RunData;
import net.goui.cosmicdungeon.dungeon.d1.DeathInventoryLayout;
import net.goui.cosmicdungeon.dungeon.d1.DeathInventoryRecovery;
import net.goui.cosmicdungeon.mercenary.MercenaryResurrectionState;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Native death/drop/pickup coverage for latest-death organization. */
public final class DeathInventoryGameTests {
    private DeathInventoryGameTests() {}

    private static final class Fixture implements AutoCloseable {
        final GameTestHelper helper;
        final ServerLevel level;
        final long runId;
        ServerPlayer player;
        final io.netty.channel.embedded.EmbeddedChannel channel = new io.netty.channel.embedded.EmbeddedChannel();
        final D1RunData data;
        final Map<Long, DungeonRunRegistryData.RunRecord> runs;
        final Map<UUID, ServerPlayer> players;
        final List<ServerPlayer> online;

        @SuppressWarnings("unchecked")
        Fixture(GameTestHelper helper, long runId) {
            this.helper = helper;
            this.runId = runId;
            level = helper.getLevel();
            var server = level.getServer();
            var profile = new GameProfile(UUID.randomUUID(), "DeathLayoutTest");
            // FakePlayer overrides die; use the real ServerPlayer lifecycle with an in-memory connection.
            player = new ServerPlayer(server, level, profile, net.minecraft.server.level.ClientInformation.createDefault());
            var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND) {
                @Override public io.netty.channel.Channel channel() { return channel; }
                @Override public boolean isConnected() { return true; }
            };
            net.neoforged.neoforge.network.registration.ChannelAttributes.setConnectionType(connection,
                    net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
            net.neoforged.neoforge.network.registration.ChannelAttributes.setPayloadSetup(connection,
                    net.neoforged.neoforge.network.registration.NetworkPayloadSetup.empty());
            player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(server, connection, player,
                    net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false)) {
                @Override public void send(net.minecraft.network.protocol.Packet<?> packet) {}
                @Override public void send(net.minecraft.network.protocol.Packet<?> packet,
                        io.netty.channel.ChannelFutureListener listener) {}
                @Override public void resetPosition() {}
                @Override public void teleport(double x, double y, double z, float yaw, float pitch) {}
            };
            var classTag = new net.minecraft.nbt.CompoundTag();
            classTag.putString(net.goui.cosmicdungeon.playerclass.api.ClassData.KEY_CLASS_ID, "metalmancer");
            classTag.putBoolean("run_temp", true);
            player.getPersistentData().put(net.goui.cosmicdungeon.playerclass.api.ClassData.ROOT_TAG, classTag);
            player.connection.player = player;
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            check(!player.hasInfiniteMaterials(), "Recovery fixture must use survival inventory capacity");
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(.5, 10.5, .5)));
            try {
                var rf = DungeonRunRegistryData.class.getDeclaredField("runsById");
                rf.setAccessible(true);
                runs = (Map<Long, DungeonRunRegistryData.RunRecord>)rf.get(DungeonRunRegistryData.get(server));
                var pf = PlayerList.class.getDeclaredField("playersByUUID");
                pf.setAccessible(true);
                players = (Map<UUID, ServerPlayer>)pf.get(server.getPlayerList());
                var lf = PlayerList.class.getDeclaredField("players");
                lf.setAccessible(true);
                online = (List<ServerPlayer>)lf.get(server.getPlayerList());
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("Native fixture unavailable", error);
            }
            var run = new DungeonRunRegistryData.RunRecord(runId, "dungeon_1", "minecraft:overworld", 0,
                    List.of(level.dimension().location().toString()), 1, "ACTIVE", "", 0,
                    List.of(player.getUUID()), List.of(), List.of());
            if (runs.containsKey(runId) || players.containsKey(player.getUUID()))
                throw new IllegalStateException("Fixture collision");
            runs.put(runId, run);
            players.put(player.getUUID(), player);
            online.add(player);
            data = D1RunData.get(server);
            check(net.goui.cosmicdungeon.mercenary.MercenaryResurrection.activeRun(player) != null,
                    "Fixture player must be an eligible connected run member");
        }

        void check(boolean condition, String message) {
            helper.assertTrue(condition, Component.literal(message));
        }

        ItemEntity drop(DeathInventoryRecovery.Provenance provenance) {
            return level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4),
                    item -> provenance.equals(DeathInventoryRecovery.provenance(item))).stream().findFirst().orElse(null);
        }

        @Override public void close() {
            players.remove(player.getUUID());
            online.removeIf(p -> p.getUUID().equals(player.getUUID()));
            if (!player.isRemoved()) level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            runs.remove(runId);
            data.clearRun(runId);
            channel.finishAndReleaseAll();
        }
    }

    public static void lifecycle(GameTestHelper helper) {
        try (var f = new Fixture(helper, Long.MAX_VALUE - 301)) {
            var server = f.level.getServer();
            var maxHealth = f.player.getAttribute(Attributes.MAX_HEALTH);
            double previousMax = maxHealth.getBaseValue();
            try {
                maxHealth.setBaseValue(28);
                f.player.setHealth(3);
                DungeonRunHealth.afterCleanup(f.player, "STARTUP_ABORT", Optional.empty());
                f.check(f.player.getHealth() == 3, "Legacy startup rollback preserves current HP");

                var helmet = new ItemStack(Items.IRON_HELMET);
                var bonus = new AttributeModifier(ResourceLocation.fromNamespaceAndPath("cosmicdungeon", "test_entry_health"),
                        10, AttributeModifier.Operation.ADD_VALUE);
                helmet.set(DataComponents.ATTRIBUTE_MODIFIERS,
                        ItemAttributeModifiers.builder().add(Attributes.MAX_HEALTH, bonus, EquipmentSlotGroup.HEAD).build());
                f.player.setItemSlot(EquipmentSlot.HEAD, helmet);
                DungeonRunHealth.afterCleanup(f.player, "ABANDONED", Optional.empty());
                f.check(f.player.getHealth() == 38, "Forfeit includes the newly restored helmet before the next tick");
                DungeonRunHealth.afterCleanup(f.player, "STARTUP_ABORT", Optional.of(32.5f));
                f.check(f.player.getHealth() == 32.5f, "Rollback restores original fractional HP with the original loadout");
                f.player.setHealth(5);
                f.check(DungeonInventoryHandoffs.reconcile(f.player) && f.player.getHealth() == 5,
                        "Reconnecting without a pending forfeit keeps the owner's health");
                f.check(!DungeonLifecycleService.completeStartup(server, f.runId) && f.player.getHealth() == 5,
                        "An active run without a startup marker cannot repeat the entry heal");
                f.player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                DungeonRunHealth.fill(f.player);
                f.check(f.player.getHealth() == 28, "Entry reads the maximum after replacing equipment");
                var saved = net.goui.cosmicdungeon.transaction.PlayerSaveProof.snapshot(f.player);
                f.check(saved.getFloatOr("Health", -1) == 28, "The native player image includes full entry health");
            } finally {
                f.player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                maxHealth.setBaseValue(previousMax);
                f.player.setHealth(f.player.getMaxHealth());
            }
            var keep = f.level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
            boolean oldKeep = keep.get();
            java.util.function.Consumer<LivingDeathEvent> cancel = event -> {
                if (event.getEntity() == f.player) event.setCanceled(true);
            };
            try {
                keep.set(false, server);
                f.player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
                f.player.getInventory().setItem(10, new ItemStack(Items.EMERALD, 2));
                var potion=net.goui.cosmicdungeon.crafting.PotionStacks.crafted(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                        Items.SPLASH_POTION,net.minecraft.world.item.alchemy.Potions.HEALING));
                potion.setCount(37);potion.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Preserved potion"));
                f.player.getInventory().setItem(11,potion.copy());
                f.player.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.TORCH, 4));

                NeoForge.EVENT_BUS.addListener(cancel);
                try {
                    f.player.setHealth(0);
                    f.player.die(f.player.damageSources().generic());
                    f.check(DeathInventoryLayout.read(f.data, f.runId, f.player) == null,
                            "Cancelled death created a layout");
                    f.check(MercenaryResurrectionState.death(f.data, f.runId, f.player.getUUID()) == null,
                            "Cancelled death created a death token");
                } finally {
                    NeoForge.EVENT_BUS.unregister(cancel);
                }

                f.player.setHealth(0);
                f.player.die(f.player.damageSources().generic());
                var death = MercenaryResurrectionState.death(f.data, f.runId, f.player.getUUID());
                var layout = DeathInventoryLayout.read(f.data, f.runId, f.player);
                f.check(death != null && layout != null && layout.death().equals(death.id()),
                        "Real death did not create one canonical layout/token");
                f.check(layout.entry(0) != null && layout.entry(10) != null
                                && layout.entry(Inventory.SLOT_OFFHAND) != null,
                        "Layout omitted inventory/hotbar/offhand contents");
                var diamond = f.drop(new DeathInventoryRecovery.Provenance(
                        f.player.getUUID(), death.id(), f.runId, 0));
                f.check(diamond != null && diamond.getItem().getCount() == 3,
                        "Physical death drop lost slot provenance");
                var potionDrop=f.drop(new DeathInventoryRecovery.Provenance(f.player.getUUID(),death.id(),f.runId,11));
                f.check(potionDrop!=null&&potionDrop.getItem().getCount()==37&&ItemStack.isSameItemSameComponents(potion,potionDrop.getItem()),
                        "Real death preserves crafted potion count and every component");
                var same = death.id();
                net.goui.cosmicdungeon.mercenary.MercenaryResurrection.prepareDeath(f.player);
                f.check(same.equals(MercenaryResurrectionState.death(
                                f.data, f.runId, f.player.getUUID()).id()),
                        "Repeated death preparation replaced the latest-death token");
                // Existing run serialization must retain layouts without changing legacy save shapes.
                try {
                    var field = D1RunData.class.getDeclaredField("CODEC");
                    field.setAccessible(true);
                    @SuppressWarnings("unchecked")
                    var codec = (com.mojang.serialization.Codec<D1RunData>)field.get(null);
                    var encoded = codec.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, f.data).getOrThrow();
                    var decoded = codec.parse(com.mojang.serialization.JsonOps.INSTANCE, encoded).getOrThrow();
                    var loaded = DeathInventoryLayout.read(decoded, f.runId, f.player);
                    f.check(loaded != null && loaded.death().equals(same)
                                    && loaded.entry(10).template().getCount() == 2,
                            "Latest layout did not survive run save/load");
                    f.check(loaded.entry(11).template().getCount()==37&&ItemStack.isSameItemSameComponents(potion,loaded.entry(11).template()),
                            "Saved death layout preserves stack limit, effect and name");
                    var legacy = codec.parse(com.mojang.serialization.JsonOps.INSTANCE,
                            com.google.gson.JsonParser.parseString("{\"runs\":[]}")).getOrThrow();
                    f.check(DeathInventoryLayout.read(legacy, f.runId, f.player) == null,
                            "Old saves must have no synthetic death layout");
                } catch (ReflectiveOperationException error) {
                    throw new IllegalStateException(error);
                }

                f.player.setHealth(f.player.getMaxHealth());
                f.check(DeathInventoryRecovery.beginPickup(f.player, diamond) != null,
                        "Latest physical drop should remain eligible after life is restored");
                var deathPosition = f.player.position();
                f.player.setHealth(0);
                f.player = server.getPlayerList().respawn(f.player, false, Entity.RemovalReason.KILLED);
                f.player.connection.player = f.player;
                f.player.setPos(deathPosition);
                f.check(DeathInventoryLayout.read(f.data, f.runId, f.player).death().equals(same),
                        "Normal native respawn must preserve latest-death layout");
                f.player.getInventory().setItem(8, new ItemStack(Items.APPLE));
                f.player.setHealth(0);
                f.player.die(f.player.damageSources().generic());
                var newer = DeathInventoryLayout.read(f.data, f.runId, f.player);
                f.check(newer != null && !newer.death().equals(same) && newer.entry(8) != null,
                        "New real death must replace previous history");
                f.player.setHealth(f.player.getMaxHealth());
                f.check(DeathInventoryRecovery.beginPickup(f.player, diamond) == null && !diamond.isRemoved(),
                        "Old-death item must remain physical but lose automatic organization");
                f.data.clearRun(f.runId);
                f.check(DeathInventoryLayout.read(f.data, f.runId, f.player) == null,
                        "Run retirement must clear the latest layout");
                helper.succeed();
            } finally {
                keep.set(oldKeep, server);
                f.level.getEntitiesOfClass(ItemEntity.class, f.player.getBoundingBox().inflate(8)).forEach(Entity::discard);
            }
        }
    }

    public static void pickup(GameTestHelper helper) {
        try (var f = new Fixture(helper, Long.MAX_VALUE - 302)) {
            var server = f.level.getServer();
            var keep = f.level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
            boolean oldKeep = keep.get();
            try {
                keep.set(false, server);
                f.player.getInventory().setItem(15, new ItemStack(Items.EMERALD, 5));
                f.player.setHealth(0);
                f.player.die(f.player.damageSources().generic());
                var death = MercenaryResurrectionState.death(f.data, f.runId, f.player.getUUID());
                var emerald = f.drop(new DeathInventoryRecovery.Provenance(
                        f.player.getUUID(), death.id(), f.runId, 15));
                f.check(emerald != null, "Expected marked emerald drop");
                f.player.setHealth(f.player.getMaxHealth());
                emerald.setNoPickUpDelay();
                emerald.playerTouch(f.player);
                f.check(f.player.getInventory().getItem(15).is(Items.EMERALD)
                                && f.player.getInventory().getItem(15).getCount() == 5,
                        "Recovered physical stack was not returned to its empty original slot");
                f.check(f.player.getInventory().getItem(0).isEmpty(),
                        "Recovery left the native first-free-slot copy behind");
            } finally {
                keep.set(oldKeep, server);
                f.level.getEntitiesOfClass(ItemEntity.class, f.player.getBoundingBox().inflate(8)).forEach(Entity::discard);
            }
        }
        try (var f = new Fixture(helper, Long.MAX_VALUE - 303)) {
            var server = f.level.getServer();
            var keep = f.level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
            boolean oldKeep = keep.get();
            try {
                keep.set(false, server);
                f.player.getInventory().setItem(4, new ItemStack(Items.DIAMOND, 2));
                f.player.setHealth(0);
                f.player.die(f.player.damageSources().generic());
                var death = MercenaryResurrectionState.death(f.data, f.runId, f.player.getUUID());
                var diamond = f.drop(new DeathInventoryRecovery.Provenance(
                        f.player.getUUID(), death.id(), f.runId, 4));
                f.check(diamond != null, "Expected marked diamond drop");
                f.player.setHealth(f.player.getMaxHealth());
                f.player.getInventory().setItem(4, new ItemStack(Items.STONE, 1));
                diamond.setNoPickUpDelay();
                diamond.playerTouch(f.player);
                f.check(f.player.getInventory().getItem(4).is(Items.STONE)
                                && f.player.getInventory().countItem(Items.DIAMOND) == 2,
                        "Occupied new contents were overwritten or recovered items were lost");
            } finally {
                keep.set(oldKeep, server);
                f.level.getEntitiesOfClass(ItemEntity.class, f.player.getBoundingBox().inflate(8)).forEach(Entity::discard);
            }
        }
        for(boolean potionCase:new boolean[]{false,true})try (var f = new Fixture(helper, Long.MAX_VALUE - (potionCase?306:304))) {
            var keep = f.level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
            boolean oldKeep = keep.get();
            try {
                keep.set(false, f.level.getServer());
                var sample=potionCase?net.goui.cosmicdungeon.crafting.PotionStacks.crafted(net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                        Items.SPLASH_POTION,net.minecraft.world.item.alchemy.Potions.HEALING)):new ItemStack(Items.EMERALD);
                f.player.getInventory().setItem(15,sample.copyWithCount(5));
                f.player.setHealth(0);
                f.player.die(f.player.damageSources().generic());
                var death = MercenaryResurrectionState.death(f.data, f.runId, f.player.getUUID());
                var emerald = f.drop(new DeathInventoryRecovery.Provenance(
                        f.player.getUUID(), death.id(), f.runId, 15));
                f.check(emerald != null, "Expected marked partial-pickup drop");
                f.player.setHealth(f.player.getMaxHealth());
                for (int slot = 0; slot < 36; slot++)
                    f.player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
                f.player.getInventory().setItem(0, sample.copyWithCount(sample.getMaxStackSize()-1));
                emerald.setNoPickUpDelay();
                emerald.playerTouch(f.player);
                f.check(emerald.getItem().getCount() == 4
                                && f.player.getInventory().getItem(0).getCount() == sample.getMaxStackSize()
                                && f.player.getInventory().getItem(15).is(Items.STONE),
                        "Partial pickup must preserve occupied target and remaining physical count; remaining="
                                + emerald.getItem().getCount() + ", slot0=" + f.player.getInventory().getItem(0)
                                + ", target=" + f.player.getInventory().getItem(15));
                f.player.getInventory().setItem(15, ItemStack.EMPTY);
                emerald.playerTouch(f.player);
                f.check(f.player.getInventory().getItem(15).getCount() == 4
                                && f.player.getInventory().getItem(0).getCount() == sample.getMaxStackSize(),
                        "Later recovery must not move preexisting matching stacks");
                f.check(ItemStack.isSameItemSameComponents(sample,f.player.getInventory().getItem(15)),
                        "Partial death-drop recovery preserves complete potion components");
            } finally {
                keep.set(oldKeep, f.level.getServer());
                f.level.getEntitiesOfClass(ItemEntity.class, f.player.getBoundingBox().inflate(8)).forEach(Entity::discard);
            }
        }
        try (var f = new Fixture(helper, Long.MAX_VALUE - 305)) {
            var keep = f.level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
            boolean oldKeep = keep.get();
            try {
                keep.set(false, f.level.getServer());
                f.player.getInventory().setItem(15, new ItemStack(Items.EMERALD, 5));
                f.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                f.player.setHealth(0);
                f.player.die(f.player.damageSources().generic());
                var death = MercenaryResurrectionState.death(f.data, f.runId, f.player.getUUID());
                var emerald = f.drop(new DeathInventoryRecovery.Provenance(
                        f.player.getUUID(), death.id(), f.runId, 15));
                f.check(emerald != null, "Expected guarded pickup drop");
                f.player.setHealth(f.player.getMaxHealth());
                var unmarked = new ItemEntity(f.level, f.player.getX(), f.player.getY(), f.player.getZ(),
                        new ItemStack(Items.EMERALD));
                f.check(!DeathInventoryRecovery.mayMerge(emerald, unmarked),
                        "Unrelated physical items must not inherit death provenance");
                unmarked.getPersistentData().merge(emerald.getPersistentData().copy());
                f.check(DeathInventoryRecovery.mayMerge(emerald, unmarked),
                        "Identical death-slot provenance must remain merge-compatible");
                unmarked.getPersistentData().getCompoundOrEmpty("cosmicdungeon_death_inventory_v1")
                        .putString("owner", UUID.randomUUID().toString());
                f.check(DeathInventoryRecovery.beginPickup(f.player, unmarked) == null
                                && !DeathInventoryRecovery.mayMerge(emerald, unmarked),
                        "Another owner's drops cannot be organized or merged as this owner's");
                f.player.containerMenu = net.minecraft.world.inventory.ChestMenu.threeRows(7, f.player.getInventory());
                f.check(DeathInventoryRecovery.beginPickup(f.player, emerald) == null,
                        "An open external inventory menu must block optional organization");
                f.player.containerMenu = f.player.inventoryMenu;
                f.player.inventoryMenu.setCarried(new ItemStack(Items.STONE));
                f.check(DeathInventoryRecovery.beginPickup(f.player, emerald) == null,
                        "Cursor custody must block optional organization");
                emerald.setNoPickUpDelay();
                emerald.playerTouch(f.player);
                f.check(f.player.getInventory().countItem(Items.EMERALD) == 5
                                && f.player.getInventory().getItem(15).isEmpty(),
                        "Unsafe organization must still allow ordinary native pickup");
                f.player.inventoryMenu.setCarried(ItemStack.EMPTY);
                var helmet = f.level.getEntitiesOfClass(ItemEntity.class, f.player.getBoundingBox().inflate(4),
                        item -> item.getItem().is(Items.IRON_HELMET)).stream().findFirst().orElseThrow();
                helmet.setNoPickUpDelay();
                helmet.playerTouch(f.player);
                f.check(f.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.IRON_HELMET),
                        "Actual recovered armor must re-equip through valid slot placement rules");
            } finally {
                keep.set(oldKeep, f.level.getServer());
                f.level.getEntitiesOfClass(ItemEntity.class, f.player.getBoundingBox().inflate(8)).forEach(Entity::discard);
            }
        }
        helper.succeed();
    }
}
