package net.goui.cosmicdungeon.item;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Read-only fallback for saves with the five removed registry names. No live item aliases. */
public final class RetiredD1Stacks {
    private RetiredD1Stacks() {}

    private record Replacement(String id, String name) {
        ItemStack finish(ItemStack stack) {
            if (name != null && stack.getComponentsPatch().get(DataComponents.CUSTOM_NAME) == null
                    && stack.getComponentsPatch().get(DataComponents.ITEM_NAME) == null) {
                stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
            }
            return stack;
        }
    }

    private static <T> Replacement replacement(DynamicOps<T> ops, MapLike<T> fields) {
        T id = fields.get("id");
        if (id == null) return null;
        return switch (ops.getStringValue(id).result().orElse("")) {
            case "cosmicdungeon:gusting_bolt" -> new Replacement("minecraft:arrow", null);
            case "cosmicdungeon:shard_of_the_mad_strider", "cosmicdungeon:fang_of_the_brute" ->
                    new Replacement("minecraft:tipped_arrow", null);
            case "cosmicdungeon:gonfalon_of_judification" -> new Replacement("minecraft:paper", "Gonfalon of Judification");
            case "cosmicdungeon:ensign_of_the_judicator" -> new Replacement("minecraft:paper", "Ensign of the Judicator");
            default -> null;
        };
    }

    private static <T> T convert(DynamicOps<T> ops, MapLike<T> fields, Replacement target) {
        var id = ops.createString("id");
        return ops.createMap(fields.entries().map(field -> field.getFirst().equals(id)
                ? Pair.of(id, ops.createString(target.id())) : field));
    }

    public static MapCodec<ItemStack> saved(MapCodec<ItemStack> vanilla) {
        return vanilla.mapResult(new MapCodec.ResultFunction<>() {
            @Override public <T> DataResult<ItemStack> apply(DynamicOps<T> ops, MapLike<T> fields, DataResult<ItemStack> original) {
                if (original.isSuccess()) return original;
                var target = replacement(ops, fields);
                if (target == null) return original;
                return ops.getMap(convert(ops, fields, target)).flatMap(m -> vanilla.decode(ops, m)).map(target::finish);
            }
            @Override public <T> RecordBuilder<T> coApply(DynamicOps<T> ops, ItemStack value, RecordBuilder<T> builder) {
                return builder;
            }
        });
    }

    public static Codec<ItemStack> single(Codec<ItemStack> vanilla) {
        return vanilla.mapResult(new Codec.ResultFunction<>() {
            @Override public <T> DataResult<Pair<ItemStack, T>> apply(DynamicOps<T> ops, T input,
                                                                      DataResult<Pair<ItemStack, T>> original) {
                if (original.isSuccess()) return original;
                var fields = ops.getMap(input).result().orElse(null);
                if (fields == null) return original;
                var target = replacement(ops, fields);
                if (target == null) return original;
                return vanilla.decode(ops, convert(ops, fields, target)).map(pair -> pair.mapFirst(target::finish));
            }
            @Override public <T> DataResult<T> coApply(DynamicOps<T> ops, ItemStack value, DataResult<T> encoded) {
                return encoded;
            }
        });
    }
}
