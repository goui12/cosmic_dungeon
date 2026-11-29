package net.goui.cosmicdungeon.crafting;

import java.util.List;
import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

@EventBusSubscriber(modid = CosmicDungeonMod.MOD_ID)
public final class StewStackSizes {
    private StewStackSizes() {}

    @SubscribeEvent
    public static void modifyDefaults(ModifyDefaultComponentsEvent event) {
        for (var stew : List.of(Items.MUSHROOM_STEW, Items.RABBIT_STEW, Items.BEETROOT_SOUP, Items.SUSPICIOUS_STEW)) {
            event.modify(stew, defaults -> defaults.set(DataComponents.MAX_STACK_SIZE, 16));
        }
    }
}
