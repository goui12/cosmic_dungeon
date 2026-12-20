package net.goui.cosmicdungeon.inventory;

import java.util.*;
import net.goui.cosmicdungeon.crafting.PotionRecipeCatalog;
import net.goui.cosmicdungeon.item.identity.ClassItemOwnership;
import net.goui.cosmicdungeon.item.identity.ItemMovementRules;
import net.goui.cosmicdungeon.playerclass.api.ClassData;
import net.goui.cosmicdungeon.playerclass.dragoon.repair.RepairComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

/** Native personal inventory slots. The persisted index never depends on recipe or class order. */
public final class BrewingPouchSlot extends Slot {
    public static final int FIRST = BrewingFuelSlot.INVENTORY_INDEX + 1;
    // Append only. Water has one slot. Powder already has its own shared fuel/reagent slot.
    static final List<Item> ITEMS = List.of(Items.POTION, Items.NETHER_WART, Items.REDSTONE,
            Items.GLOWSTONE_DUST, Items.GUNPOWDER, Items.DRAGON_BREATH, Items.SPIDER_EYE,
            Items.FERMENTED_SPIDER_EYE, Items.GLISTERING_MELON_SLICE, Items.GHAST_TEAR,
            Items.GOLDEN_CARROT, Items.MAGMA_CREAM, Items.SUGAR, Items.RABBIT_FOOT,
            Items.PUFFERFISH, Items.TURTLE_HELMET, Items.PHANTOM_MEMBRANE, Items.BREEZE_ROD,
            Items.COBWEB, Items.SLIME_BLOCK, Items.STONE);
    public static final int SIZE = ITEMS.size();
    private static final Map<FeatureFlagSet, Map<String, Set<Item>>> RECIPES = new java.util.concurrent.ConcurrentHashMap<>();
    private final Player owner;
    private final Item ingredient;

    public BrewingPouchSlot(Inventory inventory, int offset) {
        super(inventory, FIRST + offset, -2000, -2000);
        owner = inventory.player;
        ingredient = ITEMS.get(offset);
    }

    public static boolean contains(int index) { return index >= FIRST && index < FIRST + SIZE; }
    public static String title(String role) {
        return "venefex".equals(role) ? "Bloom-Cracked Burden" : "Bloomgrave Sling";
    }

    static Set<Item> components(PotionRecipeCatalog catalog, String role) {
        Set<Item> allowed = new HashSet<>();
        for (var target : catalog.targets()) if (target.classes().contains(role)) {
            for (var route : catalog.routes(target)) {
                allowed.addAll(route.ingredients());
                if (route.inputContainer() == Items.POTION && route.inputPotion().is(Potions.WATER)) allowed.add(Items.POTION);
            }
        }
        allowed.remove(Items.BLAZE_POWDER);
        return Set.copyOf(allowed);
    }

    private static Map<String, Set<Item>> recipes(FeatureFlagSet flags) {
        var catalog = PotionRecipeCatalog.classRecipes(flags);
        return Map.of("venefex", components(catalog, "venefex"), "theurgist", components(catalog, "theurgist"));
    }

    public ItemStack silhouette() {
        return ingredient == Items.POTION ? PotionContents.createItemStack(Items.POTION, Potions.WATER) : new ItemStack(ingredient);
    }

    @Override public boolean isActive() {
        if (!BrewingFuelSlot.brewer(owner)) return false;
        return RECIPES.computeIfAbsent(owner.level().enabledFeatures(), BrewingPouchSlot::recipes)
                .get(ClassData.getClassId(owner)).contains(ingredient);
    }
    @Override public boolean mayPickup(Player player) { return player == owner && isActive(); }
    @Override public boolean mayPlace(ItemStack stack) {
        if (!stack.is(ingredient) || !isActive() || ItemMovementRules.portable(stack) || RepairComponents.marked(stack)) return false;
        if (owner instanceof ServerPlayer server && !ClassItemOwnership.mayAcquire(server, stack)) return false;
        return ingredient != Items.POTION || new PotionContents(Potions.WATER).equals(stack.get(DataComponents.POTION_CONTENTS));
    }

    /** Limit Shift-click to the matching personal slot. A full slot leaves the excess in place. */
    public static Slot destination(List<Slot> slots, ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (Slot slot : slots) if ((slot instanceof BrewingPouchSlot || slot instanceof BrewingFuelSlot) && slot.mayPlace(stack))
            return slot;
        return null;
    }

    public static void returnContents(ServerPlayer player) {
        for (int i = BrewingFuelSlot.INVENTORY_INDEX; i < FIRST + SIZE; i++) BrewingFuelSlot.returnSlot(player, i);
    }

    /** Physical debit order and bottle projection must agree on the exact source stack. */
    public static int brewingIndex(int ordinal, int length) {
        int first = BrewingFuelSlot.INVENTORY_INDEX;
        return length <= first ? ordinal : (ordinal + first) % length;
    }
}
