package net.goui.cosmicdungeon.inventory;

import net.goui.cosmicdungeon.item.identity.ClassItemOwnership;
import net.goui.cosmicdungeon.item.identity.ProtectedItemRecovery;
import net.goui.cosmicdungeon.playerclass.api.ClassData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The palette positions this native slot at its right edge. Its stored item and the charge counter are independent. */
public final class BrewingFuelSlot extends Slot {
    public static final int INVENTORY_INDEX = CosmeticHat.INVENTORY_INDEX + 1;
    private final Player owner;

    public BrewingFuelSlot(Inventory inventory) {
        super(inventory, INVENTORY_INDEX, -2000, -2000);
        owner = inventory.player;
    }

    public static boolean brewer(Player player) {
        String role = ClassData.getClassId(player);
        return role.equals("theurgist") || role.equals("venefex");
    }

    @Override public boolean isActive() { return brewer(owner); }
    @Override public boolean mayPickup(Player player) { return player == owner && brewer(player); }
    @Override public boolean mayPlace(ItemStack stack) { return brewer(owner) && stack.is(Items.BLAZE_POWDER); }

    /** Physical ingress only. Accept whole rods, preserve source components and leave excess on the cursor/ground. */
    public static int insert(Player player, ItemStack source, int requested, boolean rodsAllowed) {
        if (source.isEmpty() || requested <= 0 || !brewer(player)) return 0;
        boolean rod = source.is(Items.BLAZE_ROD);
        if (!(source.is(Items.BLAZE_POWDER) || rod && rodsAllowed)) return 0;
        var inventory = player.getInventory();
        var current = inventory.getItem(INVENTORY_INDEX);
        var powder = rod ? source.transmuteCopy(Items.BLAZE_POWDER, 1) : source.copyWithCount(1);
        if (player instanceof ServerPlayer serverPlayer) {
            if (!ClassItemOwnership.mayAcquire(serverPlayer, source)) return 0;
            ClassItemOwnership.bind(serverPlayer, powder);
        }
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, powder)) return 0;
        int units = rod ? 2 : 1;
        int cap = Math.min(inventory.getMaxStackSize(), powder.getMaxStackSize());
        int accepted = Math.min(Math.min(requested, source.getCount()), (cap - current.getCount()) / units);
        if (accepted <= 0) return 0;
        inventory.setItem(INVENTORY_INDEX, powder.copyWithCount(current.getCount() + accepted * units));
        source.shrink(accepted);
        inventory.setChanged();
        return accepted;
    }

    /** Use only physically available room, even with creative infinite materials. */
    public static void returnInactive(ServerPlayer player) {
        if (!brewer(player)) BrewingPouchSlot.returnContents(player);
    }

    static void returnSlot(ServerPlayer player, int index) {
        var inventory = player.getInventory();
        var stored = inventory.getItem(index);
        if (stored.isEmpty()) return;
        ProtectedItemRecovery.validateSerializable(player, stored);
        var rest = stored.copy();
        ProtectedItemRecovery.fillPlayerStorage(player, rest);
        if (!rest.isEmpty()) {
            ProtectedItemRecovery.queueDetached(player, rest, ProtectedItemRecovery.scope(player));
            ProtectedItemRecovery.notifyPending(player);
        }
        inventory.setItem(index, ItemStack.EMPTY);
        inventory.setChanged();
    }
}
