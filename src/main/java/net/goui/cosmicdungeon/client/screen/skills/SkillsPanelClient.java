package net.goui.cosmicdungeon.client.screen.skills;

import java.io.IOException;
import java.util.*;
import java.util.function.BiConsumer;
import net.goui.cosmicdungeon.client.screen.crafting.PotionCraftClient;
import net.goui.cosmicdungeon.client.screen.crafting.PotionPaletteLayout;
import net.goui.cosmicdungeon.playerclass.api.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.*;

/** Client-only adapter. The class ID comes from the existing server class sync; no gameplay packets are invented. */
@EventBusSubscriber(modid="cosmicdungeon",value=Dist.CLIENT)
public final class SkillsPanelClient {
    public interface Provider {
        SkillsPanelModel view(LocalPlayer player);
        /** Later providers must route gameplay actions through their existing server-authorized service. */
        default void activate(LocalPlayer player,String action){}
    }
    private static final Map<String,Provider> PROVIDERS=new HashMap<>();
    private static final Map<String,SkillsPanelModel> INITIAL=new HashMap<>();
    private static BiConsumer<Screen,String> help=(screen,id)->{};
    private static SkillsPanelPreferences preferences;
    private static Screen screen;private static String classId;private static SkillsPanelState state;
    private static SharedInventoryLayout lastInventoryLayout;
    private static String lastLayoutClass = "";
    private static int reserveWidth, reserveBottom, reserveMinimum;
    private static SkillsPanelModel model;private static boolean warned;
    private SkillsPanelClient(){}
    public static void classHelp(BiConsumer<Screen,String> opener){help=Objects.requireNonNull(opener);}
    public static void register(String id,Provider provider){
        if(!ClassKeys.isKnown(id)||ClassKeys.CLASS_ID_NONE.equals(id))throw new IllegalArgumentException("Unknown class");
        PROVIDERS.put(id,Objects.requireNonNull(provider));
    }
    public static boolean inventory(Screen candidate){return candidate instanceof InventoryScreen||candidate instanceof ExtraInventoryScreen||candidate instanceof CreativeModeInventoryScreen;}
    public static SharedInventoryLayout layout(Screen candidate){
        var inventory=(AbstractContainerScreen<?>)candidate;
        return SharedInventoryLayout.of(candidate.width,candidate.height,inventory.getGuiLeft(),inventory.getGuiTop(),
                inventory.getXSize(),inventory.getYSize());
    }
    private static final SharedInventoryLayout.Rect NO_PALETTE = new SharedInventoryLayout.Rect(0, 0, 0, 0);
    private static SharedInventoryLayout skillsLayout(Screen candidate) {
        var shared = layout(candidate);
        var inventory = (AbstractContainerScreen<?>)candidate;
        // The live inventory shows a potion palette for brewers. Other classes have this space free.
        var palette = PotionCraftClient.showsPalette(candidate)
                ? PotionPaletteLayout.of(candidate.width, candidate.height, inventory.getGuiLeft(),
                        inventory.getGuiTop(), inventory.getXSize(), 0).panel() : NO_PALETTE;
        return reservePalette(shared, palette);
    }
    static SharedInventoryLayout reservePalette(SharedInventoryLayout shared,SharedInventoryLayout.Rect palette){
        return new SharedInventoryLayout(shared.group(),palette,shared.skillsDefault(),shared.account(),
                shared.worldResource(),shared.screenWidth(),shared.screenHeight(),shared.compact());
    }
    private static SkillsPanelPreferences preferences(){
        if(preferences==null)preferences=new SkillsPanelPreferences(FMLPaths.CONFIGDIR.get().resolve("cosmicdungeon-skills-layout.json"));
        return preferences;
    }
    private static boolean refresh(Screen candidate){
        var mc=Minecraft.getInstance();
        if(!inventory(candidate)||mc.player==null)return false;
        String id=ClassKeys.clamp(ClassData.getClassId(mc.player));
        if(screen!=candidate||!id.equals(classId)){
            persist();if(state!=null)state.release();
            screen=candidate;classId=id;
            lastInventoryLayout=skillsLayout(candidate);lastLayoutClass=id;
            reserveWidth=reserveBottom=reserveMinimum=0;
            state=new SkillsPanelState(lastInventoryLayout,preferences().get(id).orElse(null));
            state.enableHudPlacement();
        }else {
            lastInventoryLayout=skillsLayout(candidate);
            state.resize(lastInventoryLayout);
        }
        model = currentModel(mc, id);
        measure(mc, model, state);
        return true;
    }
    private static SkillsPanelModel currentModel(Minecraft mc, String id) {
        var provider=PROVIDERS.get(id);
        var model=provider==null || mc.player==null?INITIAL.computeIfAbsent(id,SkillsPanelModel::initial):Objects.requireNonNull(provider.view(mc.player));
        if(!model.classId().equals(id))throw new IllegalStateException("Skills provider changed class identity");
        return ClassAbilityClient.augment(model);
    }
    private static void measure(Minecraft mc, SkillsPanelModel model, SkillsPanelState state) {
        int desiredWidth = Math.max(70, SkillBindingLabels.textWidth(mc.font, model.title()) + 40);
        desiredWidth = Math.max(desiredWidth, SkillBindingLabels.textWidth(mc.font, model.resource()) + 8);
        for (var action : model.actions())
            desiredWidth = Math.max(desiredWidth, SkillBindingLabels.textWidth(mc.font, action.label()) + 22);
        state.content(model.actions().size(), desiredWidth);
    }
    public record LayoutPreview(SharedInventoryLayout.Rect bounds, SharedInventoryLayout.Rect palette,
                                SkillsPanelModel model, SkillsPanelState state) {
        public void draw(net.minecraft.client.gui.GuiGraphics graphics, SharedInventoryLayout.Rect target) {
            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(target.x()-bounds.x(),target.y()-bounds.y());
            SkillsPanelComponent.draw(graphics,Minecraft.getInstance().font,model,state,-1,-1);
            pose.popMatrix();
        }
    }
    /** Rebuild the inventory panel without opening a container or touching saved class preferences. */
    public static LayoutPreview preview(int width, int height) {
        var mc = Minecraft.getInstance();
        String id = mc.player == null ? ClassKeys.CLASS_ID_NONE : ClassKeys.clamp(ClassData.getClassId(mc.player));
        boolean known = id.equals(lastLayoutClass) && lastInventoryLayout != null
                && lastInventoryLayout.screenWidth() == width && lastInventoryLayout.screenHeight() == height;
        int left = (width - 176) / 2, top = (height - 166) / 2;
        var layout = known ? lastInventoryLayout : reservePalette(SharedInventoryLayout.of(width, height, left, top, 176, 166),
                PotionCraftClient.brewer(id) ? PotionPaletteLayout.of(width, height, left, top, 176, 0).panel() : NO_PALETTE);
        var detached = new SkillsPanelState(layout, preferences().get(id).orElse(null));
        var previewModel = currentModel(mc, id);
        measure(mc, previewModel, detached);
        if (known) detached.reserveGroup(reserveWidth, reserveBottom, reserveMinimum);
        return new LayoutPreview(detached.geometry().panel(), layout.requests(), previewModel, detached);
    }
    /** Group layout follows the actual movable panel, including after minimization or resize. */
    public static SharedInventoryLayout.Rect groupLane(Screen candidate, int width, int bottom, int minimum) {
        var full = new SharedInventoryLayout.Rect(8, 8, width, Math.max(24, bottom - 8));
        if (!inventory(candidate) || (screen != candidate || state == null) && !refresh(candidate)) return full;
        reserveWidth=width; reserveBottom=bottom; reserveMinimum=minimum;
        state.reserveGroup(width, bottom, minimum);
        var panel = state.geometry().panel();
        if (panel.x() >= full.right() || panel.right() <= full.x()) return full;
        int below = Math.max(0, bottom - panel.bottom() - 4);
        int above = Math.max(0, panel.y() - full.y() - 4);
        return above > below ? new SharedInventoryLayout.Rect(8, 8, width, Math.max(24, above))
                : new SharedInventoryLayout.Rect(8, panel.bottom() + 4, width, Math.max(24, below));
    }
    public static boolean suppressesTooltips(Screen candidate){
        return inventory(candidate) && (carrying() || screen==candidate && state!=null && state.captured());
    }
    private static boolean carrying(){
        var player=Minecraft.getInstance().player;
        return player==null||!player.containerMenu.getCarried().isEmpty()
                ||Minecraft.getInstance().screen instanceof net.goui.cosmicdungeon.mixin.client.InventoryDragAccess drag
                &&!drag.cosmicdungeon$draggingItem().isEmpty();
    }
    public static boolean hasPanelCapture(Screen candidate) {
        return candidate == screen && state != null && state.captured();
    }
    public static boolean ownsInput(Screen candidate,double x,double y){
        return PotionCraftClient.ownsInput(candidate,x,y) || !carrying()
                && candidate==screen&&state!=null&&(state.captured()||state.geometry().panel().contains(x,y));
    }
    private static void warn(Exception error){
        if(!warned){com.mojang.logging.LogUtils.getLogger().warn("Could not save Skills panel layout; original file retained",error);warned=true;}
    }
    private static void persist(){
        if(state==null||!state.dirty())return;
        try{
            if(!preferences().writable())throw new IOException("Layout is unreadable or uses a newer format");
            preferences().put(classId,state.placement());
        }catch(IOException error){warn(error);}
        state.saved();
    }
    /** Settings action resets all known class placements; no player/world data is touched. */
    public static void resetLayout(){
        try{preferences().reset();}catch(IOException error){warn(error);}
        if(state!=null){state.release();state=new SkillsPanelState(skillsLayout(screen),null);state.enableHudPlacement();}
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void init(ScreenEvent.Init.Post event){refresh(event.getScreen());}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void render(ScreenEvent.Render.Post event){
        if(!refresh(event.getScreen()))return;
        boolean held=carrying();
        if (!held && (state.captured() || state.geometry().panel().contains(event.getMouseX(), event.getMouseY())))
            ((net.goui.cosmicdungeon.client.screen.DeferredTooltipAccess)event.getGuiGraphics()).cosmicdungeon$clearTooltip();
        boolean suppress = held || state.captured() || PotionCraftClient.inputCaptured(event.getScreen());
        SkillsPanelComponent.draw(event.getGuiGraphics(),Minecraft.getInstance().font,
                model,state,suppress?-1:event.getMouseX(),suppress?-1:event.getMouseY());
        // Native carried/touchscreen item rendering stays above the movable overlay.
        ((AbstractContainerScreen<?>)event.getScreen()).renderCarriedItem(event.getGuiGraphics(),event.getMouseX(),event.getMouseY());
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void press(ScreenEvent.MouseButtonPressed.Pre event){
        if(!refresh(event.getScreen()))return;
        boolean held=carrying();
        boolean captured=state.captured();
        var result=state.press(event.getMouseX(),event.getMouseY(),event.getMouseButtonEvent().button(),held);
        if(!result.consumed()){if(captured&&!held)event.setCanceled(true);return;}
        event.setCanceled(true);
        if(result.changed())persist();
        if(result.help()){help.accept(screen,classId);return;}
        if(result.action()>=0){
            var action=model.actions().get(result.action());
            if(!action.enabled())return;
            if (ClassKeys.CLASS_ID_DRAGOON.equals(classId)
                    && (action.id().equals("portable_anvil") || action.id().equals("repair_nearby"))) {
                var mc = Minecraft.getInstance();
                if (mc.player == null || carrying()) return;
                boolean personal = action.id().equals("portable_anvil");
                mc.player.closeContainer();
                mc.player.connection.sendCommand(personal ? "repair anvil" : "repair nearby");
                return;
            }
            if(action.id().equals("guide"))help.accept(screen,classId);
            else if(net.goui.cosmicdungeon.client.SkillInputPolicy.Action.forId(action.id())!=null
                    &&net.goui.cosmicdungeon.client.SkillInputPolicy.Action.forId(action.id()).slot!=null)
                ClassAbilityClient.activate(action.id());
            else{
                var provider=PROVIDERS.get(classId);var player=Minecraft.getInstance().player;
                if(provider!=null&&player!=null)provider.activate(player,action.id());
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void drag(ScreenEvent.MouseDragged.Pre event){
        if(screen==event.getScreen()&&state!=null&&state.drag(event.getMouseX(),event.getMouseY(),event.getMouseButton(),carrying()))
            event.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void release(ScreenEvent.MouseButtonReleased.Pre event){
        if(screen==event.getScreen()&&state!=null){
            boolean owned=state.release(event.getButton());persist();if(owned&&!carrying())event.setCanceled(true);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void scroll(ScreenEvent.MouseScrolled.Pre event){
        if(!refresh(event.getScreen()))return;
        boolean held=carrying();
        if(state.captured()&&!held){state.wheel(event.getMouseX(),event.getMouseY(),event.getScrollDeltaY(),false);event.setCanceled(true);return;}
        if(state.wheel(event.getMouseX(),event.getMouseY(),event.getScrollDeltaY(),held))event.setCanceled(true);
    }
    @SubscribeEvent public static void close(ScreenEvent.Closing event){
        if(screen==event.getScreen()){persist();if(state!=null)state.release();screen=null;classId=null;state=null;model=null;}
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){
        lastInventoryLayout=null;lastLayoutClass="";reserveWidth=reserveBottom=reserveMinimum=0;
        persist();if(state!=null)state.release();screen=null;classId=null;state=null;model=null;
    }
}
