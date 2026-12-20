package net.goui.cosmicdungeon.mixin.client;
import net.goui.cosmicdungeon.inventory.BrewingPouchSlot;


import net.goui.cosmicdungeon.inventory.CosmeticHat;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeHatLayoutMixin {
    @ModifyArgs(method = "selectTab", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$SlotWrapper;<init>(Lnet/minecraft/world/inventory/Slot;III)V"))
    private void cosmicdungeon$positionHat(Args args) {
        if (args.get(0) instanceof CosmeticHat) {
            args.set(2, 35);
            args.set(3, 41);
        } else if (args.get(0) instanceof BrewingPouchSlot || args.get(0) instanceof net.goui.cosmicdungeon.inventory.BrewingFuelSlot) {
            args.set(2, -2000);
            args.set(3, -2000);
        }
    }
}
