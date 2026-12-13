package net.goui.cosmicdungeon.client.screen;

import net.goui.cosmicdungeon.CosmicDungeonMod;
import net.goui.cosmicdungeon.economy.CurrencyAmount;
import net.goui.cosmicdungeon.network.DragoonRepairPayloads;
import net.goui.cosmicdungeon.network.ModNetwork;
import net.goui.cosmicdungeon.playerclass.dragoon.repair.DragoonRepairMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.UUID;
import java.util.function.BooleanSupplier;

public class DragoonRepairScreen extends AbstractContainerScreen<DragoonRepairMenu> {
    private static final ResourceLocation BG = ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "textures/gui/container/repair_affinity_window.png");
    private static final ResourceLocation BUTTON = ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "textures/gui/repair_affinity_button.png");
    private static final ResourceLocation BUTTON_HOVER = ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "textures/gui/repair_affinity_button_hover.png");
    private static final ResourceLocation BUTTON_DISABLED = ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "textures/gui/repair_affinity_button_disabled.png");
    private static final ResourceLocation BUTTON_SELECTED = ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "textures/gui/repair_affinity_button_selected.png");
    private static final ResourceLocation SMALL_BUTTON = ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "textures/gui/repair_affinity_small_button.png");
    private static final ResourceLocation SMALL_BUTTON_HOVER = ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "textures/gui/repair_affinity_small_button_hover.png");
    private static final ResourceLocation SMALL_BUTTON_DISABLED = ResourceLocation.fromNamespaceAndPath(CosmicDungeonMod.MOD_ID, "textures/gui/repair_affinity_small_button_disabled.png");

    private boolean clearedInitialState;
    @Override protected void slotClicked(net.minecraft.world.inventory.Slot slot, int id, int button,
                                         net.minecraft.world.inventory.ClickType type) {
        if (id>=DragoonRepairMenu.WORN_START) {
            if (button==0 && type==net.minecraft.world.inventory.ClickType.PICKUP && canCustomerEdit()
                    && menu.getCarried().isEmpty() && minecraft.gameMode!=null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id-DragoonRepairMenu.WORN_START);
            return;
        }
        super.slotClicked(slot,id,button,type);
    }

    public DragoonRepairScreen(DragoonRepairMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 256;
        imageHeight = 256;
        inventoryLabelY = 162;
    }

    @Override
    protected void init() {
        if (!clearedInitialState) {
            // Clear stale data for a newly opened repair screen, but preserve the active
            // session view when Minecraft re-runs init() during resize/GUI-scale relayout.
            RepairClientState.retainFor(menu);
            clearedInitialState = true;
        }
        super.init();
        int x = leftPos;
        int y = topPos;
        addRenderableWidget(smallButton(x + 132, y + 82, "-M", () -> canCustomerEdit(), () -> false, () -> ModNetwork.sendToServer(new DragoonRepairPayloads.C2S_AdjustFee("mark", -1))));
        addRenderableWidget(smallButton(x + 158, y + 82, "+M", () -> canCustomerEdit(), () -> false, () -> ModNetwork.sendToServer(new DragoonRepairPayloads.C2S_AdjustFee("mark", 1))));
        addRenderableWidget(smallButton(x + 184, y + 82, "-T", () -> canCustomerEdit(), () -> false, () -> ModNetwork.sendToServer(new DragoonRepairPayloads.C2S_AdjustFee("trace", -1))));
        addRenderableWidget(smallButton(x + 210, y + 82, "+T", () -> canCustomerEdit(), () -> false, () -> ModNetwork.sendToServer(new DragoonRepairPayloads.C2S_AdjustFee("trace", 1))));
        for (int i = 1; i <= 4; i++) {
            final int units = i;
            addRenderableWidget(repairButton(x + 14 + (i - 1) * 58, y + 104, label(i), () -> canCustomerEdit() && hasRepairItem(), () -> currentUnits() == units, () -> ModNetwork.sendToServer(new DragoonRepairPayloads.C2S_SelectUnits(units))));
        }
        addRenderableWidget(repairButton(x + 14, y + 126, "Ready", () -> canConfirmReady(), () -> currentViewReady(), () -> ModNetwork.sendToServer(new DragoonRepairPayloads.C2S_TargetReady(true))));
        addRenderableWidget(repairButton(x + 102, y + 126, "Repair", () -> canDragoonRepair(), () -> false, () -> ModNetwork.sendToServer(new DragoonRepairPayloads.C2S_Repair())));
        addRenderableWidget(repairButton(x + 187, y + 126, "Cancel", () -> RepairClientState.currentFor(menu.containerId) != null, () -> false, () -> ModNetwork.sendToServer(new DragoonRepairPayloads.C2S_Cancel())));
    }

    @Override
    public void removed() {
        RepairClientState.clear();
        super.removed();
    }

    public int containerId() {
        return menu.containerId;
    }

    private TexturedRepairButton repairButton(int x, int y, String label, BooleanSupplier active, BooleanSupplier selected, Runnable press) {
        return new TexturedRepairButton(x, y, 55, 18, Component.literal(label), press, false, active, selected);
    }

    private TexturedRepairButton smallButton(int x, int y, String label, BooleanSupplier active, BooleanSupplier selected, Runnable press) {
        return new TexturedRepairButton(x, y, 23, 18, Component.literal(label), press, true, active, selected);
    }

    private boolean canCustomerEdit() {
        RepairClientState.View view = RepairClientState.currentFor(menu.containerId);
        return view != null && !view.viewerDragoon() && !view.targetReady() && !view.dragoonReady() && !view.dragoonRepairing();
    }

    private boolean canConfirmReady() {
        var view=RepairClientState.currentFor(menu.containerId);
        return view!=null && !view.dragoonRepairing() && !(view.viewerDragoon()?view.dragoonReady():view.targetReady());
    }
    private boolean canDragoonRepair() {
        RepairClientState.View view = RepairClientState.currentFor(menu.containerId);
        return view != null && view.viewerDragoon() && view.targetReady() && view.dragoonReady() && !view.dragoonRepairing();
    }

    private boolean hasRepairItem() {
        RepairClientState.View view = RepairClientState.currentFor(menu.containerId);
        return view != null && view.requiredUnitsToFull() > 0;
    }

    private int currentUnits() {
        RepairClientState.View view = RepairClientState.currentFor(menu.containerId);
        return view == null ? -1 : view.selectedUnits();
    }

    private boolean currentViewReady() {
        RepairClientState.View view = RepairClientState.currentFor(menu.containerId);
        return view != null && (view.viewerDragoon()?view.dragoonReady():view.targetReady());
    }

    private static String label(int i) { return switch (i) { case 1 -> "Light"; case 2 -> "Standard"; case 3 -> "Heavy"; default -> "Full"; }; }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.blit(RenderPipelines.GUI_TEXTURED, BG, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, imageWidth, imageHeight);
        g.fill(leftPos+6,topPos+5,leftPos+250,topPos+170,0xF2111015);
        g.fill(leftPos+41,topPos+170,leftPos+214,topPos+253,0xCE17151B);
        for (var slot: menu.slots) {
            int x=leftPos+slot.x, y=topPos+slot.y;
            g.fill(x-1,y-1,x+17,y+17,slot.index==0?0xFFF4C376:0xFF62564A);
            g.fill(x,y,x+16,y+16,0xFF25232A);
        }
    }

    private void line(GuiGraphics g,String label,int x,int y,int pixels,int color) {
        if (font.width(label)>pixels) label=font.plainSubstrByWidth(label,pixels-6)+"…";
        g.drawString(font,label,x,y,color,false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        var v=RepairClientState.currentFor(menu.containerId);
        int light=0xFFF6EBDB, gold=0xFFFFD083, yes=0xFF9BF4AF, no=0xFFFFACA2;
        g.drawCenteredString(font,"Repair Affinity",128,10,gold);
        if (v==null) { line(g,"Waiting for server…",20,24,215,no); return; }
        line(g,"Customer  "+v.targetName(),12,23,114,light);
        line(g,"Dragoon  "+v.dragoonName(),132,23,112,light);
        String[] labels={"Head","Chest","Legs","Feet","Repair"};
        for(int i=0;i<5;i++){
            int center=i==4?207:35+i*35;
            g.drawCenteredString(font,labels[i],center,36,gold);
            var stack=menu.getSlot(i==4?0:DragoonRepairMenu.WORN_START+i).getItem();
            if(stack.isDamageableItem())g.drawCenteredString(font,
                    (100L*(stack.getMaxDamage()-stack.getDamageValue())/stack.getMaxDamage())+"%",center,67,light);
        }
        line(g,"Fee  "+CurrencyAmount.ofTrace(v.offeredFeeTrace()).formatNormalized(),14,80,113,light);
        line(g,v.requiredMaterialCount()+" × "+v.materialDisplay(),14,92,114,v.dragoonHasMaterial()?yes:no);
        line(g,v.targetReady()?"Customer ready":"Customer waiting",12,146,115,v.targetReady()?yes:light);
        line(g,v.dragoonReady()?"Dragoon ready":"Dragoon waiting",134,146,111,v.dragoonReady()?yes:light);
        String status=v.statusMessage();
        if(status.isBlank())status=hasRepairItem()?"Repair up to "+(v.selectedUnits()*25)+"% • Both select Ready":"Select worn armor or a damaged item";
        line(g,status,12,158,232,gold);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g, mouseX, mouseY, partial);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }

    private static final class TexturedRepairButton extends Button {
        private final boolean small;
        private final BooleanSupplier activeSupplier;
        private final BooleanSupplier selectedSupplier;

        private TexturedRepairButton(int x, int y, int w, int h, Component msg, Runnable press, boolean small, BooleanSupplier activeSupplier, BooleanSupplier selectedSupplier) {
            super(x, y, w, h, msg, button -> press.run(), DEFAULT_NARRATION);
            this.small = small;
            this.activeSupplier = activeSupplier;
            this.selectedSupplier = selectedSupplier;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            active = activeSupplier.getAsBoolean();
            ResourceLocation texture = texture();
            int textureWidth = small ? 18 : 64;
            g.blit(RenderPipelines.GUI_TEXTURED, texture, getX(), getY(), 0.0F, 0.0F, width, height, 64 == textureWidth ? 64 : 18, 18, textureWidth, 18);
            int color = active ? 0xFFFFE8AF : 0xFFB4B7BB;
            g.drawCenteredString(Minecraft.getInstance().font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, color);
        }

        private ResourceLocation texture() {
            if (!active) return small ? SMALL_BUTTON_DISABLED : BUTTON_DISABLED;
            if (selectedSupplier.getAsBoolean() && !small) return BUTTON_SELECTED;
            if (isHoveredOrFocused()) return small ? SMALL_BUTTON_HOVER : BUTTON_HOVER;
            return small ? SMALL_BUTTON : BUTTON;
        }
    }

    public static final class RepairClientState {
        private static View current;
        public static void clear() { current = null; }
        public static void retainFor(DragoonRepairMenu menu) {
            if (current != null && !net.goui.cosmicdungeon.menu.SessionMenu.matches(menu, current.containerId(), current.sessionId()))
                current = null;
        }
        public static void set(View v) { current = v; }
        public static boolean setIfCurrent(int containerId, View v) { if (v == null || !isCurrentRepairContainer(containerId, v.sessionId())) return false; current = v; return true; }
        public static View current() { return current != null && isCurrentRepairContainer(current.containerId(), current.sessionId()) ? current : null; }
        public static View currentFor(int containerId) { View v = current(); return v != null && v.containerId() == containerId ? v : null; }
        private static boolean isCurrentRepairContainer(int containerId, UUID sessionId) {
            var player = Minecraft.getInstance().player;
            return player != null && player.containerMenu instanceof DragoonRepairMenu
                    && net.goui.cosmicdungeon.menu.SessionMenu.matches(player.containerMenu, containerId, sessionId);
        }
        public record View(int containerId, UUID sessionId, String dragoonName, String targetName, boolean viewerDragoon, long offeredFeeTrace, long targetBalanceTrace, long dragoonCapacityTrace, int selectedUnits, int requiredUnitsToFull, String materialItemId, String materialDisplay, int requiredMaterialCount, boolean dragoonHasMaterial, boolean targetReady, boolean dragoonReady, boolean dragoonRepairing, String statusMessage) {}
    }
}
