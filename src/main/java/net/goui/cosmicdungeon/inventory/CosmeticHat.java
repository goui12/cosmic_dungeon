package net.goui.cosmicdungeon.inventory;

import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.achievement.CosmicAchievementIds;
import net.goui.cosmicdungeon.achievement.CosmicAdvancementUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class CosmeticHat extends Slot {
    public static final int INVENTORY_INDEX = Inventory.SLOT_SADDLE + 1;
    // Both personal menus draw the frame and hit-test from this native slot. Center it beside
    // the effects row, between the avatar preview (ends at x=78) and class controls (x=98).
    static final int SLOT_X = 80, SLOT_Y = 27;
    private static final ResourceLocation EMPTY_ICON = ResourceLocation.fromNamespaceAndPath(
            CosmicDungeonMod.MOD_ID, "container/slot/hat");
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CosmicDungeonMod.MOD_ID);
    // Inventory.save owns persistence. The attachment is the same single stack seen by tracking clients.
    private static final java.util.function.Supplier<AttachmentType<ItemStack>> HAT = TYPES.register("cosmetic_hat",
            // Inventory.load runs before the owner has a game listener. Keep the stack for
            // NeoForge's initial sync, but never send a live update to an unconnected recipient.
            () -> AttachmentType.builder(() -> ItemStack.EMPTY)
                    .sync((holder, recipient) -> recipient.connection != null, ItemStack.OPTIONAL_STREAM_CODEC)
                    .build());
    private final Player owner;

    public CosmeticHat(Inventory inventory) {
        super(inventory, INVENTORY_INDEX, SLOT_X, SLOT_Y);
        this.owner = inventory.player;
    }

    public static void register(IEventBus bus) { TYPES.register(bus); }

    public static ItemStack get(Player player) {
        var hat = player.getExistingDataOrNull(HAT);
        return hat == null ? ItemStack.EMPTY : hat;
    }

    public static void store(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            if (player.hasData(HAT)) player.removeData(HAT);
        } else {
            player.setData(HAT, stack);
        }
    }

    @Override public int getMaxStackSize() { return 1; }
    @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof BlockItem; }
    @Override public ResourceLocation getNoItemIcon() { return EMPTY_ICON; }

    @Override public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
        super.setByPlayer(newStack, oldStack);
        if (owner instanceof ServerPlayer serverPlayer && !newStack.isEmpty() && mayPlace(newStack))
            CosmicAdvancementUtil.grant(serverPlayer, CosmicAchievementIds.ANONYMITY);
    }
}
