package net.goui.cosmicdungeon.playerclass.dragoon.repair;

import net.goui.cosmicdungeon.economy.CurrencyService;
import net.goui.cosmicdungeon.trade.TradeSessionData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;

/** Standard costs and hooks, with no physical block to test or damage. */
public final class PortableAnvil extends AnvilMenu {
    public PortableAnvil(int id, Inventory inventory) {
        super(id, inventory);
    }

    @Override public net.minecraft.world.inventory.MenuType<?> getType() {
        return net.goui.cosmicdungeon.menu.ModMenus.PORTABLE_ANVIL.get();
    }

    static boolean available(ServerPlayer p) {
        return DragoonRepairSessionData.isDragoon(p) && p.isAlive() && !p.isSpectator()
                && !TradeSessionData.isBusy(p) && !DragoonRepairSessionData.isBusy(p)
                && CurrencyService.transactionsAllowed(p);
    }

    public static int open(ServerPlayer p) {
        if (!available(p) || !p.containerMenu.getCarried().isEmpty()) {
            p.sendSystemMessage(Component.literal("Only an available Dragoon with an empty cursor can open the portable anvil."));
            return 0;
        }
        return p.openMenu(new SimpleMenuProvider((id, inventory, player) -> new PortableAnvil(id, inventory),
                Component.translatable("container.repair"))).isPresent() ? 1 : 0;
    }

    @Override public boolean stillValid(Player viewer) {
        return viewer == player && (viewer.level().isClientSide() || viewer instanceof ServerPlayer sp && available(sp));
    }

    @Override protected boolean mayPickup(Player viewer, boolean hasStack) {
        return stillValid(viewer) && super.mayPickup(viewer, hasStack);
    }

    @Override public void removed(Player viewer) {
        super.removed(viewer);
        // With NULL level access ItemCombinerMenu's block callback never runs.
        if (viewer instanceof ServerPlayer) clearContainer(viewer, inputSlots);
    }
}
