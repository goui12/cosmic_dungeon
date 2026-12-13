package net.goui.cosmicdungeon.playerclass.d1;

import net.goui.cosmicdungeon.playerclass.api.ClassData;
import net.goui.cosmicdungeon.playerclass.dragoon.repair.DragoonRepairSessionData;
import net.goui.cosmicdungeon.playerclass.dragoon.repair.PortableAnvil;
import net.goui.cosmicdungeon.playerclass.dragoon.repair.RepairCustody;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class DragoonAnvilGameTests {
    private DragoonAnvilGameTests() {}

    public static void repair(GameTestHelper helper) {
        try (var f = new CosmicSpawnerGameTests.Fixture(helper, Long.MAX_VALUE - 811)) {
            var p = f.player;
            f.packets.clear();
            DragoonRepairSessionData.cancelIfActive(p, "dimension changed");
            f.check(f.packets.isEmpty(), "No empty cleanup notification");
            DragoonRepairSessionData.cancel(p, "Cancelled");
            f.check(f.packets.stream().anyMatch(packet -> packet instanceof ClientboundSystemChatPacket chat
                    && chat.content().getString().contains("No active repair session")), "Manual cancel reports an absent session");
            f.check(PortableAnvil.open(p) == 0, "Other classes cannot open portable anvil");
            var tag = p.getPersistentData().getCompoundOrEmpty(ClassData.ROOT_TAG);
            tag.putString(ClassData.KEY_CLASS_ID, "dragoon");
            p.getPersistentData().put(ClassData.ROOT_TAG, tag);
            f.check(PortableAnvil.open(p) == 1, "New Dragoon can open the portable anvil");
            var menu = (PortableAnvil)p.containerMenu;
            f.check(menu.getType().create(52, p.getInventory()) instanceof PortableAnvil, "Client factory uses portable repair rules");
            var tool = new ItemStack(Items.IRON_PICKAXE);
            tool.setDamageValue(100);
            menu.getSlot(0).set(tool);
            menu.getSlot(1).set(new ItemStack(Items.IRON_INGOT));
            int cost = menu.getCost();
            f.check(cost > 0 && menu.getSlot(2).hasItem(), "Native anvil computes output and cost");
            p.experienceLevel = 0;
            f.check(!menu.getSlot(2).mayPickup(p), "Insufficient experience");
            p.experienceLevel = cost + 5;
            menu.clicked(2, 0, ClickType.PICKUP, p);
            f.check(p.experienceLevel == 5 && menu.getCarried().is(Items.IRON_PICKAXE)
                    && menu.getCarried().getDamageValue() < 100, "Normal repair consumes the exact level cost");
            f.check(!menu.getSlot(0).hasItem() && !menu.getSlot(1).hasItem(), "Consumed the two inputs once");
            menu.getSlot(0).set(new ItemStack(Items.DIAMOND_AXE));
            p.closeContainer();
            f.check(p.getInventory().countItem(Items.IRON_PICKAXE) == 1
                    && p.getInventory().countItem(Items.DIAMOND_AXE) == 1, "Close returns cursor and unspent input");
            var helmet = new ItemStack(Items.IRON_HELMET);
            helmet.setDamageValue(7);
            for (boolean replaced : new boolean[]{false, true}) {
                var replacement = replaced ? new ItemStack(Items.GOLDEN_HELMET) : ItemStack.EMPTY;
                p.setItemSlot(EquipmentSlot.HEAD, replacement);
                RepairCustody.begin(p, java.util.UUID.randomUUID(), true);
                var held = RepairCustody.read(p);
                held.putString("returnArmor", EquipmentSlot.HEAD.getName());
                held.put("target", RepairCustody.encode(p, helmet));
                RepairCustody.write(p, held);
                f.check(RepairCustody.release(p,false,true) && !RepairCustody.pending(p),
                        "Customer worn gear resolves exactly once");
                f.check(ItemStack.matches(p.getItemBySlot(EquipmentSlot.HEAD), replaced ? replacement : helmet),
                        "An occupied slot is never overwritten and an empty slot is restored");
                f.check(RepairCustody.release(p,false,true), "Recovery can safely run again");
            }
            helper.succeed();
        }
    }
}
