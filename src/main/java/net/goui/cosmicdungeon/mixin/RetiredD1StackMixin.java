package net.goui.cosmicdungeon.mixin;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import java.util.function.Supplier;
import net.goui.cosmicdungeon.item.RetiredD1Stacks;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemStack.class)
public abstract class RetiredD1StackMixin {
    @ModifyArg(method = "<clinit>", index = 1, at = @At(value = "INVOKE",
            target = "Lcom/mojang/serialization/MapCodec;recursive(Ljava/lang/String;Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static Function<Codec<ItemStack>, MapCodec<ItemStack>> cosmicdungeon$oldStacks(
            Function<Codec<ItemStack>, MapCodec<ItemStack>> factory) {
        return factory.andThen(RetiredD1Stacks::saved);
    }

    // The second lazy codec in 1.21.10 is SINGLE_ITEM_CODEC, used by single-stack fields.
    @ModifyArg(method = "<clinit>", index = 0, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/mojang/serialization/Codec;lazyInitialized(Ljava/util/function/Supplier;)Lcom/mojang/serialization/Codec;"))
    private static Supplier<Codec<ItemStack>> cosmicdungeon$oldSingle(Supplier<Codec<ItemStack>> factory) {
        return () -> RetiredD1Stacks.single(factory.get());
    }
}
