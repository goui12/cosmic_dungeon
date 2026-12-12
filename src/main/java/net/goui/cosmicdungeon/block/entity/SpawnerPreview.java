package net.goui.cosmicdungeon.block.entity;

import java.util.*;
import net.goui.cosmicdungeon.block.entity.CosmicSpawnerPreset.Slot;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.*;

/** A rendering projection only. Never send the preset, full SpawnData, item contents or loot to observers. */
final class SpawnerPreview {
    static final String KEY = "CosmicDisplayGear";
    private final EnumMap<Slot, ItemStack> equipment = new EnumMap<>(Slot.class);
    private Entity applied;

    private static <T> void visual(ItemStack from, ItemStack to, DataComponentType<T> type) {
        var value = from.get(type);
        if (value != null) to.set(type, value);
    }

    private static ItemStack displayCopy(ItemStack stack) {
        var out = new ItemStack(stack.getItem());
        visual(stack, out, DataComponents.DYED_COLOR);
        visual(stack, out, DataComponents.TRIM);
        visual(stack, out, DataComponents.ITEM_MODEL);
        visual(stack, out, DataComponents.CUSTOM_MODEL_DATA);
        visual(stack, out, DataComponents.BANNER_PATTERNS);
        visual(stack, out, DataComponents.BASE_COLOR);
        visual(stack, out, DataComponents.EQUIPPABLE);
        visual(stack, out, DataComponents.DAMAGE);
        if (stack.hasFoil() != out.hasFoil()) out.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, stack.hasFoil());
        return out;
    }

    static void write(CosmicSpawnerBlockEntity block, HolderLookup.Provider registries, CompoundTag tag) {
        if (block.isReadOnly() || "none".equals(block.getSpawnerEntityId())) return;
        var selected = block.currentSpawnData();
        var mob = selected == null ? new CompoundTag() : selected.getEntityToSpawn();
        tag.putString("SpawnerEntityId", mob.getStringOr("id", block.getSpawnerEntityId()));
        var nativeGear = TagValueInput.create(ProblemReporter.DISCARDING, registries, mob)
                .read("equipment", EntityEquipment.CODEC).orElseGet(EntityEquipment::new);
        var preset = block.getSpawnerPreset();
        var gear = new CompoundTag();
        for (var slot : Slot.values()) {
            var stack = nativeGear.get(slot.equipmentSlot);
            if (preset != null && !preset.isFutureVersion()) {
                if (preset.overridesEquipment(slot)) stack = preset.getEquipment(slot);
                if (slot == Slot.HEAD && preset.isIllagerCaptainVariant()
                        && "minecraft:pillager".equals(tag.getStringOr("SpawnerEntityId", ""))
                        && (!preset.overridesEquipment(slot) || stack.isEmpty()))
                    stack = Raid.getOminousBannerInstance(registries.lookupOrThrow(Registries.BANNER_PATTERN));
            }
            if (stack.isEmpty()) continue;
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            output.store(slot.id, ItemStack.CODEC, displayCopy(stack));
            var data = output.buildResult();
            if (data.sizeInBytes() > 8192) {
                // A large custom model list must not grow the public chunk packet without limit.
                output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
                output.store(slot.id, ItemStack.CODEC, new ItemStack(stack.getItem()));
                data = output.buildResult();
            }
            gear.merge(data);
        }
        if (!gear.isEmpty()) tag.put(KEY, gear);
    }

    void read(ValueInput input) {
        applied = null;
        equipment.clear();
        input.child(KEY).ifPresent(gear -> {
            for (var slot : Slot.values()) gear.read(slot.id, ItemStack.CODEC).ifPresent(stack -> equipment.put(slot, stack));
        });
    }

    void apply(Entity entity) {
        if (entity == applied || !(entity instanceof Mob mob)) return;
        for (var slot : Slot.values()) mob.setItemSlot(slot.equipmentSlot, equipment.getOrDefault(slot, ItemStack.EMPTY).copy());
        applied = entity;
    }
}
