// file: src/main/java/net/goui/cosmicdungeon/network/ModNetwork.java
package net.goui.cosmicdungeon.network;

import net.goui.cosmicdungeon.auth.AccessPolicy;
import net.goui.cosmicdungeon.command.SpawnerCommand;
import net.goui.cosmicdungeon.network.handler.RegionLookAllClientPayloadHandler;
import net.goui.cosmicdungeon.network.handler.RegionLookAllServerPayloadHandler;
import net.goui.cosmicdungeon.network.handler.RegionLookClientPayloadHandler;
import net.goui.cosmicdungeon.network.payload.RegionLookAllPayload;
import net.goui.cosmicdungeon.network.payload.RegionLookAllRequestPayload;
import net.goui.cosmicdungeon.network.payload.RegionLookPayload;
import net.goui.cosmicdungeon.network.payload.SpawnerLabelPayload;
import net.goui.cosmicdungeon.network.payload.SpawnerPresetKeybindPayload;
import net.goui.cosmicdungeon.playerclass.api.ClassData;
import net.goui.cosmicdungeon.playerclass.api.ClassKeys;
import net.goui.cosmicdungeon.playerclass.api.ClassNet;
import net.goui.cosmicdungeon.playerclass.api.ClassNbtUtil;
import net.goui.cosmicdungeon.redstone.rf.RfNet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;
import java.util.Objects;

public final class ModNetwork {
    private ModNetwork() {}

    public static void registerPayloadHandlers(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("42");
        registrar.playToClient(DeveloperViewPayload.TYPE, DeveloperViewPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onDeveloperView", payload)));
        registrar.playToClient(QuestAcceptedPayload.TYPE, QuestAcceptedPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onQuestAccepted", payload)));
        registrar.playToClient(TutorialHintsPayload.TYPE, TutorialHintsPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onTutorialHints", payload)));
        registrar.playToClient(ClassSkillPayloads.View.TYPE,ClassSkillPayloads.View.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onClassSkills",payload)));
        registrar.playToServer(ClassSkillPayloads.Action.TYPE,ClassSkillPayloads.Action.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.playerclass.skill.ClassSkillActions.action(player,payload);}));
        registrar.playToServer(AmmoPayloads.Cycle.TYPE,AmmoPayloads.Cycle.CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.ammunition.AmmoSelectionService.cycle(player,payload);}));
        registrar.versioned("ammo-reload-1").playToClient(AmmoPayloads.View.TYPE,AmmoPayloads.View.CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onAmmoSelection",payload)));
        registrar.playToServer(SpawnerEditorPayloads.Request.TYPE,SpawnerEditorPayloads.Request.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.spawner.editor.SpawnerEditorService.request(player,payload);}));
        registrar.playToClient(SpawnerEditorPayloads.View.TYPE,SpawnerEditorPayloads.View.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onSpawnerEditor",payload)));
        registrar.playToServer(SpawnerEditorPayloads.LibraryRequest.TYPE,SpawnerEditorPayloads.LibraryRequest.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.spawner.editor.SpawnerEditorService.library(player,payload);}));
        registrar.playToClient(SpawnerEditorPayloads.LibraryView.TYPE,SpawnerEditorPayloads.LibraryView.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onSpawnerLibrary",payload)));
        registrar.playToServer(SpawnerEditorPayloads.HoverRequest.TYPE,SpawnerEditorPayloads.HoverRequest.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.spawner.editor.SpawnerEditorService.hover(player,payload.pos());}));
        registrar.playToClient(SpawnerEditorPayloads.HoverView.TYPE,SpawnerEditorPayloads.HoverView.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onSpawnerHover",payload)));
        registrar.playToClient(BogatyrPayloads.View.TYPE,BogatyrPayloads.View.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onBogatyrActions",payload)));
        registrar.playToServer(BogatyrPayloads.ModeAction.TYPE,BogatyrPayloads.ModeAction.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrActions.mode(player,payload);}));
        registrar.playToServer(BogatyrPayloads.Action.TYPE,BogatyrPayloads.Action.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.playerclass.bogatyr.BogatyrActions.action(player,payload);}));
        registrar.playToClient(TheurgistPayloads.View.TYPE,TheurgistPayloads.View.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onTheurgistActions",payload)));
        registrar.playToServer(TheurgistPayloads.Action.TYPE,TheurgistPayloads.Action.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof net.minecraft.server.level.ServerPlayer player)
                    net.goui.cosmicdungeon.playerclass.theurgist.TheurgistActions.action(player,payload);}));
        registrar.playToClient(PotionCraftPayloads.View.TYPE, PotionCraftPayloads.View.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onPotionCraft",payload)));
        registrar.playToServer(PotionCraftPayloads.Request.TYPE, PotionCraftPayloads.Request.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.crafting.PotionCraftActions.request(player,payload);}));
        registrar.playToServer(PotionCraftPayloads.Action.TYPE, PotionCraftPayloads.Action.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.crafting.PotionCraftActions.action(player,payload);}));
        registrar.playToClient(ClassResourcePayloads.View.TYPE,ClassResourcePayloads.View.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onClassResource",payload)));
        registrar.playToServer(ClassResourcePayloads.Recycle.TYPE,ClassResourcePayloads.Recycle.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer player)
                    net.goui.cosmicdungeon.playerclass.resource.ClassResourceService.recycle(player,payload);}));
        registrar.playToServer(LeaderboardPayloads.Request.TYPE,LeaderboardPayloads.Request.CODEC,
            (payload,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof net.minecraft.server.level.ServerPlayer player)
                net.goui.cosmicdungeon.leaderboard.LeaderboardService.request(player,payload);}));
        registrar.playToClient(LeaderboardPayloads.View.TYPE,LeaderboardPayloads.View.CODEC,
            (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onLeaderboard",payload)));
        registrar.playToClient(CurrencyBalancePayload.TYPE,CurrencyBalancePayload.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onCurrencyBalance",payload)));

        /* =====================================================================================
         * RF (central registration; feature-local packet definitions)
         * ===================================================================================== */
        RfNet.register(registrar);

        /* ===================== SHAKE ===================== */

        registrar.playToClient(
                CompanionshipTeleportPayloads.S2C_Open.TYPE,
                CompanionshipTeleportPayloads.S2C_Open.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onOpenCompanionshipTeleport", payload))
        );

        registrar.playToServer(
                CompanionshipTeleportPayloads.C2S_Select.TYPE,
                CompanionshipTeleportPayloads.C2S_Select.STREAM_CODEC,
                (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer sp) net.goui.cosmicdungeon.potion.CompanionshipTeleportService.teleport(sp, payload.targetPlayerId());
                }
        );

        registrar.playToClient(
                ShakeScreenPayload.TYPE,
                ShakeScreenPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        ClientNetworkDispatch.dispatch("onShakeScreen", payload)
                )
        );

        /* ===================== SPAWNER LABEL (CLIENT TOGGLE; SERVER-AUTHORITATIVE) ===================== */

        registrar.playToClient(
                SpawnerLabelPayload.TYPE,
                SpawnerLabelPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onSpawnerLabel", payload))
        );

        
        registrar.playToServer(
                SpawnerPresetKeybindPayload.TYPE,
                SpawnerPresetKeybindPayload.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    int slot = payload.slot();
                    if (slot < 1 || slot > 5) return;
                    SpawnerCommand.loadPresetFromKeybind(sp, slot);
                }
        );

/* ===================== RIFT (SERVER-AUTHORITATIVE) ===================== */

        registrar.playToServer(
                RiftPayloads.C2S_RequestRiftConfig.TYPE,
                RiftPayloads.C2S_RequestRiftConfig.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    if (!(sp.level() instanceof ServerLevel level)) return;

                    var data = net.goui.cosmicdungeon.rift.RiftRegistryData.get(level);
                    var clicked = payload.clickedTilePos();

                    List<String> destinations = data.listDestinationNamesSorted();

                    if (!AccessPolicy.isDeveloper(sp)) {
                        ctx.reply(new RiftPayloads.S2C_RiftConfig(
                                clicked,
                                clicked,
                                "NO PERMISSION",
                                "",
                                false,
                                destinations
                        ));
                        return;
                    }

                    if (sp.blockPosition().distManhattan(clicked) > 16) {
                        ctx.reply(new RiftPayloads.S2C_RiftConfig(
                                clicked,
                                clicked,
                                "TOO FAR",
                                "",
                                false,
                                destinations
                        ));
                        return;
                    }

                    var anchorOpt = data.getAnchorForTile(level, clicked);

                    if (anchorOpt.isEmpty()) {
                        ctx.reply(new RiftPayloads.S2C_RiftConfig(
                                clicked,
                                clicked,
                                "",
                                "",
                                false,
                                destinations
                        ));
                        return;
                    }

                    var anchor = net.minecraft.core.BlockPos.of(anchorOpt.getAsLong());
                    var portal = data.getPortal(level, anchor).orElse(null);

                    String name = portal == null ? "" : portal.portalName();
                    String dest = portal == null ? "" : portal.destinationName();
                    boolean reset = portal != null && portal.resetTrigger();

                    ctx.reply(new RiftPayloads.S2C_RiftConfig(
                            clicked,
                            anchor,
                            name == null ? "" : name,
                            dest == null ? "" : dest,
                            reset,
                            destinations
                    ));
                }
        );

        registrar.playToServer(
                RiftPayloads.C2S_SaveRiftConfig.TYPE,
                RiftPayloads.C2S_SaveRiftConfig.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    if (!(sp.level() instanceof ServerLevel level)) return;

                    if (!AccessPolicy.isDeveloper(sp)) {
                        ctx.reply(new RiftPayloads.S2C_SaveResult(payload.anchorPos(), false, "No permission."));
                        return;
                    }

                    var data = net.goui.cosmicdungeon.rift.RiftRegistryData.get(level);
                    var anchor = payload.anchorPos();

                    if (sp.blockPosition().distManhattan(anchor) > 16) {
                        ctx.reply(new RiftPayloads.S2C_SaveResult(anchor, false, "Too far from rift to configure."));
                        return;
                    }

                    var result = data.setPortalConfig(
                            level,
                            anchor,
                            payload.riftName(),
                            payload.destinationName(),
                            payload.resetTrigger()
                    );

                    if (result instanceof net.goui.cosmicdungeon.rift.RiftRegistryData.SaveResult.Ok) {
                        ctx.reply(new RiftPayloads.S2C_SaveResult(anchor, true, "Rift saved."));
                    } else if (result instanceof net.goui.cosmicdungeon.rift.RiftRegistryData.SaveResult.BadDestination bd) {
                        ctx.reply(new RiftPayloads.S2C_SaveResult(anchor, false, "Unknown destination: " + bd.name()));
                    } else {
                        ctx.reply(new RiftPayloads.S2C_SaveResult(anchor, false, "Rift not found."));
                    }
                }
        );

        registrar.playToClient(
                RiftPayloads.S2C_RiftConfig.TYPE,
                RiftPayloads.S2C_RiftConfig.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        ClientNetworkDispatch.dispatch("onRiftConfig", payload)
                )
        );

        registrar.playToClient(
                RiftPayloads.S2C_SaveResult.TYPE,
                RiftPayloads.S2C_SaveResult.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        ClientNetworkDispatch.dispatch("onRiftSaveResult", payload)
                )
        );

        /* ===================== CLASS (SERVER-AUTHORITATIVE) ===================== */

        registrar.playToClient(
                ClassPayloads.S2C_ClassSync.TYPE,
                ClassPayloads.S2C_ClassSync.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    var player = ctx.player();
                    if (player == null) return;

                    String cls = Objects.requireNonNullElse(payload.classId(), ClassKeys.CLASS_ID_NONE);
                    ClassNbtUtil.setClassId(player, cls);

                    CompoundTag pd = player.getPersistentData();
                    CompoundTag root = pd.getCompoundOrEmpty(ClassData.ROOT_TAG).copy();

                    if (ClassKeys.CLASS_ID_METALMANCER.equals(cls)) {
                        root.put(ClassData.KEY_EXTRA, payload.extraNbt() == null ? new CompoundTag() : payload.extraNbt());
                    } else {
                        root.remove(ClassData.KEY_EXTRA);
                    }

                    pd.put(ClassData.ROOT_TAG, root);
                })
        );

        registrar.playToServer(
                ClassPayloads.C2S_RequestClass.TYPE,
                ClassPayloads.C2S_RequestClass.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    ClassNet.sendFullTo(sp);
                }
        );

        registrar.playToServer(
                ClassPayloads.C2S_Action.TYPE,
                ClassPayloads.C2S_Action.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    ClassNet.handleMetalmancerAction(sp, payload.actionId());
                }
        );

        registrar.playToServer(
                ClassPayloads.C2S_OpenMetalmancerInventory.TYPE,
                ClassPayloads.C2S_OpenMetalmancerInventory.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    ClassNet.openMetalmancerInventory(sp);
                }
        );

        registrar.playToServer(ClassPayloads.C2S_TamsinAction.TYPE, ClassPayloads.C2S_TamsinAction.STREAM_CODEC,
                (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer sp)
                        net.goui.cosmicdungeon.npc.tamsin.TamsinService.action(sp, payload.containerId(), payload.action());
                });

        registrar.playToServer(
                ClassPayloads.C2S_RequestSelectorData.TYPE,
                ClassPayloads.C2S_RequestSelectorData.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    ClassNet.sendSelectorDataTo(sp);
                }
        );

        registrar.playToServer(
                ClassPayloads.C2S_SelectClass.TYPE,
                ClassPayloads.C2S_SelectClass.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;

                    if (sp.containerMenu.containerId != payload.containerId()
                            || !net.goui.cosmicdungeon.block.custom.ClassSelectorTeleportUtil.validSelectionSession(sp)){
                        ctx.reply(new ClassPayloads.S2C_SelectResult(false,"Speak with Tamsin Vane to choose a class.",ClassData.getClassId(sp)));return;
                    }
                    String requested = payload.classId();
                    String clamped = ClassKeys.clamp(requested);

                    if (ClassNet.isDisabledClassSelection(clamped)) {
                        String now = Objects.requireNonNullElse(ClassNbtUtil.getClassId(sp), ClassKeys.CLASS_ID_NONE);
                        ctx.reply(new ClassPayloads.S2C_SelectResult(false, "Class is currently disabled: " + clamped, now));
                        ClassNet.sendSelectorDataTo(sp);
                        return;
                    }

                    String normalized = ClassNet.normalizeRequestedClass(sp, requested);

                    if (ClassKeys.CLASS_ID_NONE.equals(normalized)) {
                        ctx.reply(new ClassPayloads.S2C_SelectResult(false, "Select a Dungeon 1 class.", ClassData.getClassId(sp)));
                        return;
                    }
                    net.goui.cosmicdungeon.block.custom.ClassSelectorReadyManager.withdraw(sp);
                    ClassNet.applySelectedClass(sp, normalized);
                    var selectorMenu = (net.goui.cosmicdungeon.menu.ClassSelectorMenu) sp.containerMenu;
                    if (selectorMenu.tamsinNpc() != null)
                        selectorMenu.setStage(net.goui.cosmicdungeon.npc.tamsin.TamsinFlow.Stage.READY);

                    String now = Objects.requireNonNullElse(ClassNbtUtil.getClassId(sp), ClassKeys.CLASS_ID_NONE);
                    ctx.reply(new ClassPayloads.S2C_SelectResult(true, "Class selected: " + now, now));
                    ClassNet.sendSelectorDataTo(sp);


                }
        );

        registrar.playToClient(
                ClassPayloads.S2C_SelectorData.TYPE,
                ClassPayloads.S2C_SelectorData.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        ClientNetworkDispatch.dispatch("onClassSelectorData", payload)
                )
        );

        registrar.playToClient(
                ClassPayloads.S2C_SelectResult.TYPE,
                ClassPayloads.S2C_SelectResult.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        ClientNetworkDispatch.dispatch("onClassSelectorResult", payload)
                )
        );


        registrar.playToServer(TamsinTaxPayloads.Action.TYPE, TamsinTaxPayloads.Action.STREAM_CODEC,
                (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer sp)
                        net.goui.cosmicdungeon.npc.tamsin.TamsinTaxService.action(sp, payload);
                });
        registrar.playToClient(TamsinTaxPayloads.View.TYPE, TamsinTaxPayloads.View.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onTamsinTaxView", payload)));

        registrar.playToServer(PartyPayloads.Action.TYPE, PartyPayloads.Action.STREAM_CODEC,
                (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer sp)
                        net.goui.cosmicdungeon.npc.tamsin.D1PartyService.action(sp, payload);
                });
        registrar.playToClient(PartyPayloads.View.TYPE, PartyPayloads.View.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onD1PartyView", payload)));

        registrar.playToServer(PartyPayloads.Resurrect.TYPE,PartyPayloads.Resurrect.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{
                    if(ctx.player() instanceof ServerPlayer player)
                        net.goui.cosmicdungeon.mercenary.MercenaryResurrection.accept(player,payload);
                }));

        registrar.playToClient(PartyPayloads.RevivePrompt.TYPE,PartyPayloads.RevivePrompt.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onMercenaryRevivePrompt",payload)));

        registrar.playToServer(PartyInspectionPayloads.Request.TYPE,PartyInspectionPayloads.Request.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->{
                    if(ctx.player() instanceof ServerPlayer player)
                        net.goui.cosmicdungeon.npc.tamsin.PartyInspectionService.request(player,payload);
                }));
        registrar.playToClient(PartyInspectionPayloads.View.TYPE,PartyInspectionPayloads.View.STREAM_CODEC,
                (payload,ctx)->ctx.enqueueWork(()->ClientNetworkDispatch.dispatch("onPartyInspection",payload)));

        /* ===================== VENDOR ===================== */
        registrar.playToClient(VendorPayloads.S2C_VendorBalance.TYPE, VendorPayloads.S2C_VendorBalance.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onVendorBalance", payload)));

        registrar.playToServer(VendorPayloads.C2S_VendorSaleDecision.TYPE, VendorPayloads.C2S_VendorSaleDecision.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    ctx.reply(net.goui.cosmicdungeon.vendor.VendorService.confirmSale(sp, payload.containerId(), payload.token(), payload.confirm()));
                });
        registrar.playToClient(VendorPayloads.S2C_VendorSaleQuote.TYPE, VendorPayloads.S2C_VendorSaleQuote.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onVendorSaleQuote", payload)));


        registrar.playToServer(
                VendorPayloads.C2S_RequestVendorPurchase.TYPE,
                VendorPayloads.C2S_RequestVendorPurchase.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    ctx.reply(net.goui.cosmicdungeon.vendor.VendorService.tryPurchase(sp, payload.vendorEntityId(), payload.offerId()));
                }
        );

        registrar.playToServer(
                VendorPayloads.C2S_RequestVendorSellSelected.TYPE,
                VendorPayloads.C2S_RequestVendorSellSelected.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    ctx.reply(net.goui.cosmicdungeon.vendor.VendorService.trySellSelected(sp, payload.vendorEntityId(), payload.slotIndexes()));
                }
        );

        registrar.playToServer(
                VendorPayloads.C2S_RequestVendorSellAll.TYPE,
                VendorPayloads.C2S_RequestVendorSellAll.STREAM_CODEC,
                (payload, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer sp)) return;
                    ctx.reply(net.goui.cosmicdungeon.vendor.VendorService.trySellAll(sp, payload.vendorEntityId()));
                }
        );

        registrar.playToClient(
                VendorPayloads.S2C_OpenVendor.TYPE,
                VendorPayloads.S2C_OpenVendor.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        ClientNetworkDispatch.dispatch("onOpenVendor", payload)
                )
        );

        registrar.playToClient(
                VendorPayloads.S2C_VendorPurchaseResult.TYPE,
                VendorPayloads.S2C_VendorPurchaseResult.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        ClientNetworkDispatch.dispatch("onVendorPurchaseResult", payload)
                )
        );

        registrar.playToServer(TradePayloads.C2S_RequestTrade.TYPE, TradePayloads.C2S_RequestTrade.STREAM_CODEC, (payload, ctx) -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            var server = sp.level().getServer();
            if (server == null) return;
            var target = server.getPlayerList().getPlayerByName(payload.targetName());
            if (target == null || target == sp) {
                sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("Unable to trade with that player right now."));
                return;
            }
            net.goui.cosmicdungeon.trade.TradeSessionData.invite(sp, target);
        });
        registrar.playToServer(TradePayloads.C2S_RequestLookTrade.TYPE, TradePayloads.C2S_RequestLookTrade.STREAM_CODEC, (payload, ctx) -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            handleLookTradeRequest(sp, payload.targetPlayerId());
        });
        registrar.playToServer(TradePayloads.C2S_AcceptTrade.TYPE, TradePayloads.C2S_AcceptTrade.STREAM_CODEC, (payload, ctx) -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            var server = sp.level().getServer();
            if (server == null) return;
            var inviter = server.getPlayerList().getPlayerByName(payload.inviterName());
            if (inviter == null) {
                sp.sendSystemMessage(net.minecraft.network.chat.Component.literal("That trade inviter is no longer online."));
                return;
            }
            net.goui.cosmicdungeon.trade.TradeSessionData.acceptInvite(sp, inviter);
        });
        registrar.playToServer(TradePayloads.C2S_UpdateCurrencyOffer.TYPE, TradePayloads.C2S_UpdateCurrencyOffer.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) { var s0=net.goui.cosmicdungeon.trade.TradeSessionData.get(sp); if (s0!=null) s0.setCurrency(sp, payload.traceAmount()); } });
        registrar.playToServer(TradePayloads.C2S_AdjustCurrencyOffer.TYPE, TradePayloads.C2S_AdjustCurrencyOffer.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) { var s0=net.goui.cosmicdungeon.trade.TradeSessionData.get(sp); if (s0!=null) s0.adjustCurrency(sp, payload.denominationId(), payload.deltaCount()); } });
        registrar.playToServer(TradePayloads.C2S_Ready.TYPE, TradePayloads.C2S_Ready.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) { var s0=net.goui.cosmicdungeon.trade.TradeSessionData.get(sp); if (s0!=null) s0.setReady(sp, payload.ready()); } });
        registrar.playToServer(TradePayloads.C2S_Confirm.TYPE, TradePayloads.C2S_Confirm.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) { var s0=net.goui.cosmicdungeon.trade.TradeSessionData.get(sp); if (s0!=null) s0.setConfirm(sp, payload.confirm()); } });
        registrar.playToServer(TradePayloads.C2S_Cancel.TYPE, TradePayloads.C2S_Cancel.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) net.goui.cosmicdungeon.trade.TradeSessionData.cancel(sp, "Cancelled"); });
        registrar.playToClient(
                TradePayloads.S2C_TradePromptState.TYPE,
                TradePayloads.S2C_TradePromptState.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        ClientNetworkDispatch.dispatch("onTradePromptState", payload)
                )
        );
        registrar.playToClient(
                TradePayloads.S2C_TradeState.TYPE,
                TradePayloads.S2C_TradeState.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() ->
                        ClientNetworkDispatch.dispatch("onTradeState", payload)
                )
        );

        registrar.playToServer(DragoonRepairPayloads.C2S_AdjustFee.TYPE, DragoonRepairPayloads.C2S_AdjustFee.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) { var s0=net.goui.cosmicdungeon.playerclass.dragoon.repair.DragoonRepairSessionData.get(sp); if (s0!=null) s0.adjustFee(sp, payload.denominationId(), payload.deltaCount()); } });
        registrar.playToServer(DragoonRepairPayloads.C2S_SelectUnits.TYPE, DragoonRepairPayloads.C2S_SelectUnits.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) { var s0=net.goui.cosmicdungeon.playerclass.dragoon.repair.DragoonRepairSessionData.get(sp); if (s0!=null) s0.selectUnits(sp, payload.units()); } });
        registrar.playToServer(DragoonRepairPayloads.C2S_TargetReady.TYPE, DragoonRepairPayloads.C2S_TargetReady.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) { var s0=net.goui.cosmicdungeon.playerclass.dragoon.repair.DragoonRepairSessionData.get(sp); if (s0!=null) s0.setReady(sp, payload.ready()); } });
        registrar.playToServer(DragoonRepairPayloads.C2S_Repair.TYPE, DragoonRepairPayloads.C2S_Repair.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) { var s0=net.goui.cosmicdungeon.playerclass.dragoon.repair.DragoonRepairSessionData.get(sp); if (s0!=null) s0.repair(sp); } });
        registrar.playToServer(DragoonRepairPayloads.C2S_Cancel.TYPE, DragoonRepairPayloads.C2S_Cancel.STREAM_CODEC, (payload, ctx) -> { if (ctx.player() instanceof ServerPlayer sp) net.goui.cosmicdungeon.playerclass.dragoon.repair.DragoonRepairSessionData.cancel(sp, "Cancelled"); });
        registrar.playToClient(DragoonRepairPayloads.S2C_State.TYPE, DragoonRepairPayloads.S2C_State.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> ClientNetworkDispatch.dispatch("onDragoonRepairState", payload)));

        /* ===================== REGION LOOK ===================== */

        registrar.playToClient(
                RegionLookPayload.TYPE,
                RegionLookPayload.STREAM_CODEC,
                RegionLookClientPayloadHandler::handle
        );

        registrar.playToServer(
                RegionLookAllRequestPayload.TYPE,
                RegionLookAllRequestPayload.STREAM_CODEC,
                RegionLookAllServerPayloadHandler::handle
        );

        registrar.playToClient(
                RegionLookAllPayload.TYPE,
                RegionLookAllPayload.STREAM_CODEC,
                RegionLookAllClientPayloadHandler::handle
        );
    }

    private static void handleLookTradeRequest(ServerPlayer sender, java.util.UUID targetPlayerId) {
        var server = sender.level().getServer();
        if (server == null) return;

        ServerPlayer target = server.getPlayerList().getPlayer(targetPlayerId);
        if (target == null || target == sender) {
            sender.sendSystemMessage(net.minecraft.network.chat.Component.literal("Unable to trade with that player right now."));
            return;
        }
        if (!sender.level().dimension().equals(target.level().dimension())) {
            sender.sendSystemMessage(net.minecraft.network.chat.Component.literal("Unable to trade with that player right now."));
            return;
        }
        if (sender.distanceToSqr(target) > 3.25D * 3.25D) {
            sender.sendSystemMessage(net.minecraft.network.chat.Component.literal("Look at a player within 3 blocks to request a trade."));
            return;
        }
        if (!isApproximatelyLookingAt(sender, target)) {
            sender.sendSystemMessage(net.minecraft.network.chat.Component.literal("Look at a player within 3 blocks to request a trade."));
            return;
        }

        net.goui.cosmicdungeon.trade.TradeSessionData.invite(sender, target);
    }

    private static boolean isApproximatelyLookingAt(ServerPlayer sender, ServerPlayer target) {
        Vec3 eye = sender.getEyePosition();
        Vec3 end = eye.add(sender.getLookAngle().scale(3.25D));
        return target.getBoundingBox().inflate(0.25D).clip(eye, end).isPresent();
    }

    public static void sendToServer(CustomPacketPayload payload) {
        ClientNetworkDispatch.sendToServer(payload);
    }

    public static void sendTo(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }
}
