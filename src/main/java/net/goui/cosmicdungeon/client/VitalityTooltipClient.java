package net.goui.cosmicdungeon.client;

import net.goui.cosmicdungeon.playerclass.theurgist.VitalityPotions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid="cosmicdungeon",value=Dist.CLIENT)
public final class VitalityTooltipClient {
    private VitalityTooltipClient(){}
    @SubscribeEvent public static void tooltip(ItemTooltipEvent event){
        // PotionContents supplies the localized effect duration and exact Max Health modifier.
        if (VitalityPotions.in(event.getItemStack()).isPresent())
            event.getToolTip().add(Component.literal("Does not heal. Stronger ranks replace weaker ranks. Equal ranks do not refresh.")
                    .withStyle(ChatFormatting.GRAY));
    }
}
