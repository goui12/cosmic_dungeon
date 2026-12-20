package net.goui.cosmicdungeon.client.screen.crafting;

import java.util.*;
import java.util.function.Consumer;
import net.goui.cosmicdungeon.client.screen.ClassInventoryPresentation;
import net.goui.cosmicdungeon.client.screen.DeferredTooltipAccess;
import net.goui.cosmicdungeon.crafting.PotionRecipeCatalog;
import net.goui.cosmicdungeon.inventory.BrewingFuelSlot;
import net.goui.cosmicdungeon.network.PotionCraftPayloads.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

/** Always-visible class inventory list; server quotes remain the only authority for crafting. */
@EventBusSubscriber(modid = "cosmicdungeon", value = Dist.CLIENT)
public final class PotionCraftClient {
    private static final PotionPaletteState STATE = new PotionPaletteState();
    private static AbstractContainerScreen<?> screen;
    private static String role = "";
    private static PotionFavorites favorites;
    private static BrewingFuelSlot fuelSlot;
    private static BrewingPouchPanel pouch;
    private static Frame frame;
    private record Frame(PotionPaletteLayout geometry, List<Entry> entries, long run, long revision) {}

    private static int pressedButtons, retryTicks;
    private static double scrollGrab = -1;
    private static FeatureFlagSet catalogFlags;
    private static int previewRank=-1;
    private static PotionRecipeCatalog catalog;
    private PotionCraftClient() {}
    public static void actions(Consumer<Action> actions, Consumer<Request> requests) { STATE.actions(actions, requests); }
    public static void receive(View view) { STATE.receive(view); }
    public static void clear() { STATE.clear(); resetScreen(); PotionPaletteComponent.clearCache(); }
    public static boolean brewer(String id) { return "theurgist".equals(id) || "venefex".equals(id); }
    private static boolean dragging(AbstractContainerScreen<?> candidate) {
        return !((net.goui.cosmicdungeon.mixin.client.InventoryDragAccess)candidate).cosmicdungeon$draggingItem().isEmpty();
    }
    private static boolean eligible(AbstractContainerScreen<?> candidate) {
        var mc = Minecraft.getInstance();
        return mc.screen == candidate && mc.player != null && mc.player.isAlive()
                && mc.player.containerMenu == candidate.getMenu() && brewer(ClassInventoryPresentation.theme().classId());
    }
    public static boolean showsPalette(Screen candidate) {
        return ClassInventoryPresentation.supports(candidate) && eligible((AbstractContainerScreen<?>)candidate);
    }
    private static boolean current(Screen candidate) {
        if (!showsPalette(candidate)) {
            if (candidate == screen) close();
            return false;
        }
        String id = ClassInventoryPresentation.theme().classId();
        if (candidate != screen || !id.equals(role)) {
            close(); screen = (AbstractContainerScreen<?>)candidate; role = id;
            var mc = Minecraft.getInstance();
            favorites = new PotionFavorites(FMLPaths.CONFIGDIR.get().resolve("cosmicdungeon/potion-favorites"), mc.player.getUUID(), role);
            STATE.favorites(favorites.keys());
            fuelSlot = screen.getMenu().slots.stream().filter(BrewingFuelSlot.class::isInstance)
                    .map(BrewingFuelSlot.class::cast).findFirst().orElse(null);
            pouch = new BrewingPouchPanel(screen.getMenu(), id);
            var flags = mc.level.enabledFeatures();
            if (catalog == null || !flags.equals(catalogFlags)) {
                catalog = PotionRecipeCatalog.classRecipes(flags); catalogFlags = flags;
            }
            previewRank=-1;
        }
        int level=net.goui.cosmicdungeon.client.screen.skills.ClassAbilityClient.level(id);
        int rank=net.goui.cosmicdungeon.playerclass.theurgist.VitalityPotions.rank(level).amplifier();
        if(previewRank!=rank){
            previewRank=rank;
            STATE.preview(catalog.targets().stream().filter(t -> t.classes().contains(id)
                    &&net.goui.cosmicdungeon.playerclass.theurgist.VitalityPotions.craftable(t.id(),level))
                    .map(t -> new Entry(t.id(), PotionContents.createItemStack(t.container(), t.potion()), 0, 0, 0, 0, List.of())).toList());
        }
        return STATE.ensureOpen();
    }
    private static void resetScreen() {
        screen = null; role = ""; fuelSlot = null; pouch = null; favorites = null; frame = null;
        pressedButtons = retryTicks = 0; scrollGrab = -1;
    }
    private static void close() { STATE.close(); resetScreen(); }
    private static PotionPaletteLayout layout() {
        var geometry = PotionPaletteLayout.of(screen.width, screen.height, screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), STATE.entries().size(), STATE.first(), STATE.maxMaterials(), true);
        STATE.first(geometry.first()); return geometry;
    }
    public static boolean inputCaptured(Screen candidate) { return candidate == screen && pressedButtons != 0; }
    public static boolean ownsInput(Screen candidate, double x, double y) { return current(candidate) && layout().panel().contains(x, y); }
    @SubscribeEvent public static void init(ScreenEvent.Init.Post event) { current(event.getScreen()); }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void render(ScreenEvent.Render.Post event) {
        if (!current(event.getScreen())) return;
        var geometry = layout(); var graphics = event.getGuiGraphics();
        int mx = event.getMouseX(), my = event.getMouseY();
        if (geometry.panel().contains(mx, my)) ((DeferredTooltipAccess)graphics).cosmicdungeon$clearTooltip();
        boolean suppressTooltip = dragging(screen) || scrollGrab >= 0 || !screen.getMenu().getCarried().isEmpty();
        var fuel = fuelSlot != null && fuelSlot.isActive() ? fuelSlot.getItem() : ItemStack.EMPTY;
        PotionPaletteComponent.draw(graphics, geometry, STATE, role, fuel, suppressTooltip ? -1 : mx, suppressTooltip ? -1 : my);
        pouch.draw(graphics, geometry.panel(), suppressTooltip ? -1 : mx, suppressTooltip ? -1 : my);
        frame = new Frame(geometry, STATE.entries(), STATE.view().run(), STATE.view().revision());
        screen.renderCarriedItem(graphics, mx, my);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void press(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!ownsInput(event.getScreen(), event.getMouseX(), event.getMouseY())) return;
        event.setCanceled(true);
        int button = event.getMouseButtonEvent().button();
        if (button >= 0 && button < 8) pressedButtons |= 1 << button;
        if (dragging(screen)) return;
        double x = event.getMouseX(), y = event.getMouseY();
        var geometry = layout();
        var mc = Minecraft.getInstance();
        if (pouch.contains(geometry.panel(), x, y)) {
            if ((button == 0 || button == 1) && mc.gameMode != null) {
                var slot = pouch.press(geometry.panel(), x, y);
                if (slot != null && slot.isActive()) mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId,
                        slot.index, button, mc.hasShiftDown() ? ClickType.QUICK_MOVE : ClickType.PICKUP, mc.player);
            }
            return;
        }
        if (geometry.fuelSlot().contains(x, y)) {
            if ((button == 0 || button == 1) && fuelSlot != null && fuelSlot.isActive() && mc.gameMode != null) {
                ClickType type = mc.hasShiftDown() ? ClickType.QUICK_MOVE : ClickType.PICKUP;
                mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, fuelSlot.index, button, type, mc.player);
            }
            return;
        }
        if (button != 0) return;
        if (geometry.maxFirst() > 0 && geometry.track().contains(event.getMouseX(), event.getMouseY())) {
            scrollGrab = geometry.thumb().contains(event.getMouseX(), event.getMouseY()) ? event.getMouseY() - geometry.thumb().y() : geometry.thumb().height() / 2.0;
            STATE.first(geometry.offsetAt(event.getMouseY(), scrollGrab)); return;
        }
        // A quote, rank unlock or scroll can reorder the list between the rendered frame and this press.
        if (frame == null || !frame.geometry().equals(geometry) || frame.run() != STATE.view().run()) return;
        int index = geometry.indexAt(x, y);
        if (index < 0) return;
        var shown = frame.entries().get(index);
        var tile = geometry.tiles().get(index - geometry.first());
        var carried = screen.getMenu().getCarried();
        if (PotionPaletteLayout.card(tile, shown.materials().size()).star().contains(x, y)) {
            if (carried.isEmpty()) {
                favorites.toggle(shown.targetId());
                STATE.favorites(favorites.keys());
                STATE.first(0);
                frame = null;
            }
            return;
        }
        if (frame.revision() != STATE.view().revision()) return;
        if (!carried.isEmpty() && !ItemStack.isSameItemSameComponents(carried, shown.output())) return;
        STATE.craft(shown.targetId(), mc.hasShiftDown());
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (event.getScreen() != screen) return;
        int button = event.getButton();
        if (button < 0 || button >= 8) return;
        int mask = 1 << button;
        if ((pressedButtons & mask) != 0) { event.setCanceled(true); pressedButtons &= ~mask; }
        if (button == 0) scrollGrab = -1;
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void drag(ScreenEvent.MouseDragged.Pre event) {
        if (net.goui.cosmicdungeon.client.screen.skills.SkillsPanelClient.hasPanelCapture(event.getScreen())
                || !current(event.getScreen())) return;
        if (pressedButtons != 0 || ownsInput(event.getScreen(), event.getMouseX(), event.getMouseY())) {
            event.setCanceled(true);
            if (scrollGrab >= 0 && event.getMouseButton() == 0 && !dragging(screen))
                STATE.first(layout().offsetAt(event.getMouseY(), scrollGrab));
        }
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!ownsInput(event.getScreen(), event.getMouseX(), event.getMouseY())) return;
        event.setCanceled(true);
        if (!dragging(screen) && event.getScrollDeltaY() != 0) {
            int delta = event.getScrollDeltaY() > 0 ? -1 : 1;
            var geometry = layout();
            if (pouch.contains(geometry.panel(), event.getMouseX(), event.getMouseY())) pouch.scroll(geometry.panel(), delta);
            else STATE.first(Math.clamp(STATE.first() + delta, 0, geometry.maxFirst()));
        }
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (screen != null && Minecraft.getInstance().screen != screen) { close(); return; }
        // Invalid/temporarily unavailable server sessions close themselves. Retry at most once per second.
        if (screen != null && ++retryTicks >= 20) { retryTicks = 0; STATE.refreshUnavailable(); }
    }
    @SubscribeEvent public static void closing(ScreenEvent.Closing event) { if (screen == event.getScreen()) close(); }
    @SubscribeEvent public static void clone(ClientPlayerNetworkEvent.Clone event) { clear(); }
    @SubscribeEvent public static void login(ClientPlayerNetworkEvent.LoggingIn event) { clear(); catalog = null; catalogFlags = null; }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { clear(); catalog = null; catalogFlags = null; }
}
