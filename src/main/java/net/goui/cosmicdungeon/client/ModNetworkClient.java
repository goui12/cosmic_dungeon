// file: src/main/java/net/goui/cosmicdungeon/client/ModNetworkClient.java
package net.goui.cosmicdungeon.client;

import net.goui.cosmicdungeon.client.rift.RiftConfigScreen;
import net.goui.cosmicdungeon.client.screen.ClassSelectorScreen;
import net.goui.cosmicdungeon.client.screen.CompanionshipTeleportScreen;
import net.goui.cosmicdungeon.network.ClassPayloads;
import net.goui.cosmicdungeon.network.RiftPayloads;
import net.goui.cosmicdungeon.network.ShakeScreenPayload;
import net.goui.cosmicdungeon.network.TradePayloads;
import net.goui.cosmicdungeon.network.DragoonRepairPayloads;
import net.goui.cosmicdungeon.client.screen.DragoonRepairScreen.RepairClientState;
import net.goui.cosmicdungeon.network.VendorPayloads;
import net.goui.cosmicdungeon.network.CompanionshipTeleportPayloads;
import net.goui.cosmicdungeon.client.screen.VendorScreen;
import net.goui.cosmicdungeon.client.screen.VendorScreen.VendorClientState;
import net.goui.cosmicdungeon.client.screen.TradeScreen.TradeClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.goui.cosmicdungeon.network.payload.RegionLookAllPayload;
import net.goui.cosmicdungeon.network.payload.RegionLookPayload;
import net.goui.cosmicdungeon.network.payload.SpawnerLabelPayload;
import net.goui.cosmicdungeon.region.client.RegionLookClient;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/**
 * Client-only implementations called reflectively from common code.
 * Keep ALL client-only imports here.
 *
 * IMPORTANT:
 * - ModNetwork already calls ctx.enqueueWork (main thread).
 * - So these methods should run immediately (no extra Minecraft.execute nesting).
 */
public final class ModNetworkClient {
    private static final Logger LOGGER = LogUtils.getLogger();

    private ModNetworkClient() {}

    public static void onScroll(net.goui.cosmicdungeon.scroll.ScrollPayloads.Open payload) {
        net.goui.cosmicdungeon.scroll.client.ScrollScreen.open(payload);
    }

    public static void onDeveloperView(net.goui.cosmicdungeon.network.DeveloperViewPayload payload) {
        net.goui.cosmicdungeon.client.developer.DeveloperViewClient.accept(payload);
    }

    public static void onQuestAccepted(net.goui.cosmicdungeon.network.QuestAcceptedPayload payload) {
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        net.goui.cosmicdungeon.client.video.QuestIntroScreen.confirmed(payload.containerId());
    }

    public static void onTutorialHints(net.goui.cosmicdungeon.network.TutorialHintsPayload payload) {
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        net.goui.cosmicdungeon.client.tutorial.TutorialHintsClient.accept(payload);
    }

    public static void onClassSkills(net.goui.cosmicdungeon.network.ClassSkillPayloads.View payload){
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        net.goui.cosmicdungeon.client.screen.skills.ClassAbilityClient.actions(ModNetworkClient::sendToServer);
        net.goui.cosmicdungeon.client.screen.skills.ClassAbilityClient.receive(payload);
    }
    public static void onAmmoSelection(net.goui.cosmicdungeon.network.AmmoPayloads.View payload){AmmoKeybindClient.receive(payload);}
    public static void onSpawnerEditor(net.goui.cosmicdungeon.network.SpawnerEditorPayloads.View payload){
        net.goui.cosmicdungeon.client.screen.spawner.SpawnerEditorClient.receive(payload);
    }
    public static void onSpawnerLibrary(net.goui.cosmicdungeon.network.SpawnerEditorPayloads.LibraryView payload){
        net.goui.cosmicdungeon.client.screen.spawner.SpawnerEditorClient.receiveLibrary(payload);
    }
    public static void onSpawnerHover(net.goui.cosmicdungeon.network.SpawnerEditorPayloads.HoverView payload){
        SpawnerHoverClient.receive(payload);
    }
    public static void onBogatyrActions(net.goui.cosmicdungeon.network.BogatyrPayloads.View payload){
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        net.goui.cosmicdungeon.client.screen.skills.BogatyrClient.accept(payload);
    }
    public static void onPotionCraft(net.goui.cosmicdungeon.network.PotionCraftPayloads.View payload) {
        net.goui.cosmicdungeon.client.screen.crafting.PotionCraftClient.receive(payload);
    }
    public static void onTheurgistActions(net.goui.cosmicdungeon.network.TheurgistPayloads.View payload){
        net.goui.cosmicdungeon.client.screen.skills.TheurgistClient.receive(payload);
    }
    public static void onSupplyRequests(net.goui.cosmicdungeon.network.SupplyRequestPayloads.View payload){
        net.goui.cosmicdungeon.client.screen.requests.SupplyRequestsClient.receive(
                new net.goui.cosmicdungeon.client.screen.requests.SupplyRequestsSnapshot(
                        payload.runId(),payload.revision(),payload.active(),payload.alive(),payload.canRequest(),
                        payload.cards().stream().map(card->new net.goui.cosmicdungeon.client.screen.requests.SupplyRequestsSnapshot.Card(
                                card.requestId(),card.requesterId(),card.requesterName(),card.requesterClass(),card.resourceId(),
                                card.yield(),card.ingredients().stream().map(item->
                                    new net.goui.cosmicdungeon.client.screen.requests.SupplyRequestsSnapshot.Ingredient(item.stack())).toList(),
                                card.canAccept())).toList()));
    }
    public static void onClassResource(net.goui.cosmicdungeon.network.ClassResourcePayloads.View payload){
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        net.goui.cosmicdungeon.client.screen.skills.ClassResourceClient.receive(
                new net.goui.cosmicdungeon.client.screen.skills.ClassResourceSnapshot(
                        payload.runId(),payload.resourceId(),payload.amount(),payload.cap(),
                        payload.active(),payload.alive(),payload.recyclable(),payload.revision()));
    }
    public static void onLeaderboard(net.goui.cosmicdungeon.network.LeaderboardPayloads.View payload){
        net.goui.cosmicdungeon.client.screen.LeaderboardScreen.receive(payload);
    }
    public static void onCurrencyBalance(net.goui.cosmicdungeon.network.CurrencyBalancePayload payload) {
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        net.goui.cosmicdungeon.client.economy.CurrencyBalanceClient.receive(payload);
    }

    public static void onShakeScreen(ShakeScreenPayload payload) {
        ClientShakeHandler.startShake(2.0F, 1.0F);
    }

    public static void onClassSelectorData(ClassPayloads.S2C_SelectorData payload) {
        ClassSelectorScreen.onSelectorData(payload);
    }

    public static void onTamsinTaxView(net.goui.cosmicdungeon.network.TamsinTaxPayloads.View payload) {
        ClassSelectorScreen.onTaxView(payload);
    }

    public static void onMercenaryRevivePrompt(net.goui.cosmicdungeon.network.PartyPayloads.RevivePrompt payload){
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        net.goui.cosmicdungeon.client.screen.D1PartyHud.revivePrompt(payload);
    }
    public static void onPartyInspection(net.goui.cosmicdungeon.network.PartyInspectionPayloads.View payload) {
        net.goui.cosmicdungeon.client.screen.PartyInspectionScreen.receive(payload);
        net.goui.cosmicdungeon.client.screen.PartyInspectionHover.receive(payload);
    }
    public static void onD1PartyView(net.goui.cosmicdungeon.network.PartyPayloads.View payload) {
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        if (payload.containerId() == -1) net.goui.cosmicdungeon.client.screen.D1PartyHud.receive(payload);
        else ClassSelectorScreen.onPartyView(payload);
    }

    public static void onClassSelectorResult(ClassPayloads.S2C_SelectResult payload) {
        ClassSelectorScreen.onSelectResult(payload);
    }

    public static void onRegionAccess(net.goui.cosmicdungeon.network.RegionRecordingPayloads.Access payload) {
        net.goui.cosmicdungeon.region.client.RegionRecorder.accept(payload);
    }

    public static void onRegionLook(RegionLookPayload payload) {
        RegionLookClient.handle(payload);
    }

    public static void onRegionLookAll(RegionLookAllPayload payload) {
        RegionLookClient.handleAll(payload);
    }

    public static void onRiftConfig(RiftPayloads.S2C_RiftConfig payload) {
        RiftConfigScreen.onServerConfig(payload);
    }

    public static void onRiftSaveResult(RiftPayloads.S2C_SaveResult payload) {
        RiftConfigScreen.onServerSaveResult(payload);
    }

    public static void onSpawnerLabel(SpawnerLabelPayload payload) {
        CosmicSpawnerHoverOverlay.setEnabled(payload.enabled());
    }

    public static void onOpenCompanionshipTeleport(CompanionshipTeleportPayloads.S2C_Open payload) {
        Minecraft.getInstance().setScreen(new CompanionshipTeleportScreen(payload.players()));
    }

    private static boolean activeSession(int containerId, java.util.UUID sessionId, Class<?> menuType) {
        var player = Minecraft.getInstance().player;
        return player != null && menuType.isInstance(player.containerMenu)
                && net.goui.cosmicdungeon.menu.SessionMenu.matches(player.containerMenu, containerId, sessionId);
    }

    public static void onOpenVendor(VendorPayloads.S2C_OpenVendor payload) {
        if (!activeSession(payload.containerId(), payload.sessionId(), net.goui.cosmicdungeon.menu.VendorMenu.class)) return;
        var profileId = ResourceLocation.tryParse(payload.profileId());
        VendorClientState.set(new VendorClientState.VendorView(
                payload.containerId(), payload.sessionId(), payload.vendorEntityId(),
                profileId,
                payload.vendorDisplayName(),
                payload.storeDisplayName(),
                payload.balanceTrace(),
                payload.pricingGroup(),
                java.util.List.copyOf(payload.offers()),
                new java.util.HashSet<>(payload.unlockedOffers())
        ));
    }

    public static void onVendorSaleQuote(VendorPayloads.S2C_VendorSaleQuote payload) {
        if (!activeSession(payload.containerId(), payload.sessionId(), net.goui.cosmicdungeon.menu.VendorMenu.class)) return;
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        if (Minecraft.getInstance().screen instanceof VendorScreen screen) screen.showSaleQuote(payload);
    }

    public static void onVendorPurchaseResult(VendorPayloads.S2C_VendorPurchaseResult payload) {
        if (!activeSession(payload.containerId(), payload.sessionId(), net.goui.cosmicdungeon.menu.VendorMenu.class)) return;
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        updateVendorBalance(payload.newBalanceTrace());
        if (payload.ok()) VendorScreen.clearSelectionsIfOpen();
    }

    public static void onVendorBalance(VendorPayloads.S2C_VendorBalance payload) {
        if (activeSession(payload.containerId(), payload.sessionId(), net.goui.cosmicdungeon.menu.VendorMenu.class))
            updateVendorBalance(payload.balanceTrace());
    }

    private static void updateVendorBalance(long balance) {
        var current = VendorClientState.current();
        if (current != null)
            VendorClientState.set(new VendorClientState.VendorView(current.containerId(), current.sessionId(),
                    current.vendorEntityId(), current.profileId(), current.title(), current.storeDisplayName(),
                    balance, current.pricingGroup(), current.offers(), current.unlockedOffers()));
    }

    public static void onTradePromptState(TradePayloads.S2C_TradePromptState payload) {
        TradePromptClientState.setHidePrompt(payload.hidePrompt());
    }

    public static void onTradeState(TradePayloads.S2C_TradeState payload) {
        if (!activeSession(payload.containerId(), payload.sessionId(), net.goui.cosmicdungeon.trade.TradeMenu.class)) return;
        net.goui.cosmicdungeon.console.client.ViewEvents.accept(payload);
        TradeClientState.set(new TradeClientState.TradeView(
                payload.containerId(),
                payload.sessionId(),
                payload.selfName(),
                payload.otherName(),
                payload.selfBalanceTrace(),
                payload.otherBalanceTrace(),
                payload.selfOfferedTrace(),
                payload.otherOfferedTrace(),
                payload.offerRevision(),
                payload.selfApproved(),
                payload.otherApproved(),
                payload.statusMessage()
        ));
    }

    public static void onDragoonRepairState(DragoonRepairPayloads.S2C_State payload) {
        boolean accepted = RepairClientState.setIfCurrent(
                payload.containerId(),
                new RepairClientState.View(payload.containerId(), payload.sessionId(), payload.dragoonName(), payload.targetName(), payload.viewerDragoon(), payload.offeredFeeTrace(), payload.targetBalanceTrace(), payload.dragoonCapacityTrace(), payload.selectedUnits(), payload.requiredUnitsToFull(), payload.materialItemId(), payload.materialDisplay(), payload.requiredMaterialCount(), payload.dragoonHasMaterial(), payload.targetReady(), payload.dragoonReady(), payload.dragoonRepairing(), payload.statusMessage())
        );
        if (!accepted) {
            LOGGER.debug("Ignoring Dragoon Repair state for inactive container {}", payload.containerId());
        }
    }

    public static void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
    }
}
