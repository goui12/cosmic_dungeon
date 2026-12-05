package net.goui.cosmicdungeon.client;

import com.google.common.reflect.TypeToken;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.inventory.CosmeticHat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** The inventory preview and world renderer both consume this extracted avatar state. */
@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID, value = Dist.CLIENT)
public final class CosmeticHatRender {
    private CosmeticHatRender() {}

    @SubscribeEvent
    public static void register(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<AvatarRenderer<?>>() {}, CosmeticHatRender::extract);
    }

    private static void extract(LivingEntity avatar, AvatarRenderState state) {
        if (!(avatar instanceof Player player)) return;
        ItemStack hat = CosmeticHat.get(player);
        if (!(hat.getItem() instanceof BlockItem item)) return;

        state.headEquipment = ItemStack.EMPTY;
        if (item.getBlock() instanceof AbstractSkullBlock skull) {
            state.wornHeadType = skull.getType();
            state.wornHeadProfile = hat.get(DataComponents.PROFILE);
            state.headItem.clear();
        } else {
            state.wornHeadType = null;
            state.wornHeadProfile = null;
            Minecraft.getInstance().getItemModelResolver().updateForLiving(state.headItem, hat, ItemDisplayContext.HEAD, player);
        }
    }
}
