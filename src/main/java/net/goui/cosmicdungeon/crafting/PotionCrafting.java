package net.goui.cosmicdungeon.crafting;

import java.util.*;
import net.goui.cosmicdungeon.playerclass.theurgist.VitalityPotions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;

/** Server-only selection/transaction facade for the later inventory palette. No client-controlled recipes. */
public final class PotionCrafting {
    public record Offer(int own, int shared, BrewingFuel.View fuel, int steps, int powders) {}
    private record Catalog(FeatureFlagSet flags, PotionRecipeCatalog recipes, PotionRecipeSelection selection) {}
    private record Stock(Map<String, Integer> own, Map<String, Integer> pooled) {}
    private record QuoteCache(long run, String role, int rank, int charges, Stock stock, List<net.goui.cosmicdungeon.network.PotionCraftPayloads.Entry> entries) {}
    private static final Map<ServerPlayer, QuoteCache> QUOTES = new WeakHashMap<>();
    private static final Map<MinecraftServer, Catalog> CATALOGS = new WeakHashMap<>();
    private PotionCrafting() {}
    private static Catalog data(ServerPlayer player) {
        var server = player.level().getServer(); var flags = player.level().enabledFeatures(); var old = CATALOGS.get(server);
        if (old == null || !old.flags().equals(flags)) {
            var recipes = PotionRecipeCatalog.classRecipes(flags); old = new Catalog(flags, recipes, new PotionRecipeSelection(recipes)); CATALOGS.put(server, old);
        }
        return old;
    }
    public static PotionRecipeCatalog catalog(ServerPlayer player) { return data(player).recipes(); }
    public static BrewingFuel.View fuel(ServerPlayer player) {
        var state = SharedCraftData.get(player.level().getServer()).fuel(player.getUUID());
        return new BrewingFuel.View(BrewingFuel.charges(state), BrewingFuel.PER_POWDER);
    }
    private static Stock stock(ServerPlayer player, net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData.RunRecord run, boolean fresh) {
        var stocks = new ArrayList<Map<String, Integer>>();
        for (var owner : SharedCrafting.participants(player, run)) {
            if (!fresh && !(CraftingWork.probe != null && CraftingWork.probe.legacy)) {
                stocks.add(SharedCrafting.potionStock(owner));
            } else {
                // Execution keeps fresh detached images. Tests may reintroduce the measured old preview path.
                var inventory = SharedCrafting.inventory(owner, fresh);
                if (CraftingWork.probe != null) {
                    CraftingWork.probe.stockBuilds++; CraftingWork.probe.stockSlots += inventory.size();
                }
                stocks.add(PotionRecipeSelection.inventoryStock(inventory));
            }
        }
        return new Stock(stocks.getFirst(), PotionRecipeSelection.combine(stocks));
    }
    public static Offer quote(ServerPlayer player, long expected, String targetId) {
        var catalog = data(player); var target = catalog.recipes().target(targetId); var fuel = fuel(player);
        var run = target == null || !VitalityPotions.craftable(targetId,VitalityPotions.level(player)) ? null : SharedCrafting.run(player, expected, target.classes());
        if (run == null || !SharedCrafting.availableOwner(player, false) || SharedCraftData.get(player.level().getServer()).pendingRun(expected) != null)
            return new Offer(0, 0, fuel, 0, 0);
        var stock = stock(player, run, false); var planner = catalog.selection();
        var choice = planner.choose(targetId, stock.own(), fuel.charges());
        if (choice == null) choice = planner.choose(targetId, stock.pooled(), fuel.charges());
        var counts = planner.capacities(targetId, stock.own(), stock.pooled(), fuel.charges());
        return new Offer(counts.own(), counts.shared(),
                fuel, choice == null ? 0 : choice.fuel().steps(), choice == null ? 0 : choice.fuel().powders());
    }
    private static SharedCrafting.Recipe recipe(ServerPlayer player, long expected, String targetId, boolean cursor) {
        var catalog = data(player); var target = catalog.recipes().target(targetId);
        var run = target == null || !VitalityPotions.craftable(targetId,VitalityPotions.level(player)) ? null : SharedCrafting.run(player, expected, target.classes());
        var journal = SharedCraftData.get(player.level().getServer());
        if (run == null || !SharedCrafting.availableOwner(player, false, cursor) || journal.pendingRun(expected) != null) return null;
        var fuel = journal.fuel(player.getUUID()); var stock = stock(player, run, true);
        var choice = catalog.selection().choose(targetId, stock.own(), BrewingFuel.charges(fuel));
        if (choice == null) choice = catalog.selection().choose(targetId, stock.pooled(), BrewingFuel.charges(fuel));
        if (choice == null) return null;
        var route = choice.option().route(); var requirements = new ArrayList<SharedCrafting.Requirement>();
        requirements.add(new SharedCrafting.Requirement(PotionRecipeSelection.inputKey(route), 1, stack -> PotionRecipeSelection.matchesInput(route, stack)));
        var ingredients = new LinkedHashMap<Item, Integer>();
        route.ingredients().forEach(item -> ingredients.merge(item, 1, Integer::sum));
        if (choice.fuel().powders() > 0) ingredients.merge(Items.BLAZE_POWDER, choice.fuel().powders(), Integer::sum);
        ingredients.forEach((item, count) -> requirements.add(new SharedCrafting.Requirement(PotionRecipeSelection.itemKey(item), count, stack -> stack.is(item))));
        var output = PotionStacks.crafted(PotionContents.createItemStack(target.container(), target.potion()));
        return new SharedCrafting.Recipe(target.id(), output.getHoverName().getString(), target.classes(), requirements, output, BrewingFuel.plan(fuel, route.steps()), cursor, PotionRecipeSelection.inputKey(route));
    }
    static SharedCraftPlan prepare(ServerPlayer player, long expected, String targetId) {
        var recipe = recipe(player, expected, targetId, false); return recipe == null ? null : SharedCrafting.prepare(player, expected, recipe);
    }
    public static boolean craft(ServerPlayer player, long expected, String targetId) {
        var recipe = recipe(player, expected, targetId, false); return recipe != null && SharedCrafting.craft(player, expected, recipe);
    }
    static SharedCraftPlan prepare(ServerPlayer player, long expected, String targetId, boolean shift) {
        var recipe = recipe(player, expected, targetId, !shift);
        return recipe == null ? null : SharedCrafting.prepare(player, expected, recipe);
    }
    public static boolean craft(ServerPlayer player, long expected, String targetId, boolean shift) {
        var recipe = recipe(player, expected, targetId, !shift);
        return recipe != null && SharedCrafting.craft(player, expected, recipe);
    }
    /** Inventory stock is scanned once per open palette, not once per recipe. Unchanged stock reuses all capacities. */
    public static net.goui.cosmicdungeon.network.PotionCraftPayloads.View view(ServerPlayer player, long revision) {
        if (CraftingWork.probe != null) CraftingWork.probe.viewCalls++;
        var role = net.goui.cosmicdungeon.playerclass.api.ClassData.getClassId(player);
        var record = net.goui.cosmicdungeon.dungeon.DungeonRunRegistryData.get(player.level().getServer()).findRunForPlayer(player.getUUID()).orElse(null);
        var run = record == null ? null : SharedCrafting.run(player, record.runId(), Set.of("theurgist", "venefex"));
        if (run == null || !SharedCrafting.availableOwner(player, false, true)
                || SharedCraftData.get(player.level().getServer()).pendingRun(run.runId()) != null)
            return net.goui.cosmicdungeon.network.PotionCraftPayloads.View.empty(revision);
        var fuel = fuel(player); var stock = stock(player, run, false); var old = QUOTES.get(player);
        int potionLevel=VitalityPotions.level(player), rank=VitalityPotions.rank(potionLevel).amplifier();
        if (old == null || old.run() != run.runId() || !old.role().equals(role) || old.rank()!=rank || old.charges() != fuel.charges() || !old.stock().equals(stock)) {
            if (CraftingWork.probe != null) CraftingWork.probe.quoteBuilds++;
            var catalog = data(player); var planner = catalog.selection();
            var entries = new ArrayList<net.goui.cosmicdungeon.network.PotionCraftPayloads.Entry>();
            for (var target : catalog.recipes().targets()) if (target.classes().contains(role) && VitalityPotions.craftable(target.id(),potionLevel)) {
                entries.add(entry(target, planner, stock.own(), stock.pooled(), fuel.charges()));
            }
            old = new QuoteCache(run.runId(), role, rank, fuel.charges(), stock, List.copyOf(entries)); QUOTES.put(player, old);
        }
        return new net.goui.cosmicdungeon.network.PotionCraftPayloads.View(run.runId(), revision, role, fuel.charges(), fuel.capacity(), old.entries());
    }
    /** Exactly the route preference used by execution, built only when the bounded stock/fuel cache changes. */
    public static net.goui.cosmicdungeon.network.PotionCraftPayloads.Entry entry(PotionRecipeCatalog.Target target,
            PotionRecipeSelection planner, Map<String, Integer> ownStock, Map<String, Integer> pooledStock, int charges) {
        if (CraftingWork.probe != null) CraftingWork.probe.entryBuilds++;
        var choice = planner.choose(target.id(), ownStock, charges);
        if (choice == null) choice = planner.choose(target.id(), pooledStock, charges);
        if (choice == null) choice = planner.closest(target.id(), pooledStock, charges);
        var materials = new ArrayList<net.goui.cosmicdungeon.network.PotionCraftPayloads.Material>();
        if (choice != null) {
            String input = PotionRecipeSelection.inputKey(choice.option().route());
            materials.add(material(input, choice.requirements().get(input), ownStock, pooledStock));
            var order = new LinkedHashSet<String>();
            for (var ingredient : choice.option().route().ingredients()) order.add(PotionRecipeSelection.itemKey(ingredient));
            if (choice.fuel().powders() > 0) order.add(PotionRecipeSelection.itemKey(net.minecraft.world.item.Items.BLAZE_POWDER));
            for (var key : order)
                materials.add(material(key, choice.requirements().get(key), ownStock, pooledStock));
        }
        var counts = planner.capacities(target.id(), ownStock, pooledStock, charges);
        return new net.goui.cosmicdungeon.network.PotionCraftPayloads.Entry(target.id(),
                PotionStacks.crafted(PotionContents.createItemStack(target.container(), target.potion())),
                counts.own(), counts.shared(),
                choice == null ? 0 : choice.fuel().steps(), choice == null ? 0 : choice.fuel().powders(), materials);
    }
    private static net.goui.cosmicdungeon.network.PotionCraftPayloads.Material material(String key, int needed,
            Map<String, Integer> own, Map<String, Integer> pooled) {
        return new net.goui.cosmicdungeon.network.PotionCraftPayloads.Material(key, needed,
                own.getOrDefault(key, 0), pooled.getOrDefault(key, 0));
    }
    public static void forget(ServerPlayer player) { QUOTES.remove(player); }
    public static void stopped() { CATALOGS.clear(); QUOTES.clear(); }
}
