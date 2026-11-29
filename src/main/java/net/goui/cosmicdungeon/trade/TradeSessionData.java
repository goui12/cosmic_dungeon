package net.goui.cosmicdungeon.trade;

import net.goui.cosmicdungeon.achievement.TradeAchievementService;
import net.goui.cosmicdungeon.economy.CurrencyDenomination;
import net.goui.cosmicdungeon.economy.CurrencyService;
import net.goui.cosmicdungeon.network.TradePayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TradeSessionData {
    private static final long INVITE_EXPIRATION_TICKS = 20L * 30L;
    private static final long REQUEST_COOLDOWN_TICKS = 20L * 3L;

    private static final Map<InviteKey, PendingInvite> invites = new HashMap<>();
    private static final Map<UUID, TradeSession> sessions = new HashMap<>();
    private static final Map<UUID, Long> lastInviteByRequester = new HashMap<>();

    private TradeSessionData() {}

    public static void invite(ServerPlayer from, ServerPlayer to) {
        if (from == null) return;
        if (to == null) {
            from.sendSystemMessage(Component.literal("That player is not online."));
            return;
        }

        cleanupExpiredInvites(from);
        if (!adventureAllowsTrade(from, to)) return;

        if (from.getUUID().equals(to.getUUID())) {
            from.sendSystemMessage(Component.literal("You cannot trade with yourself."));
            return;
        }
        if (isBusy(from)) {
            from.sendSystemMessage(Component.literal("You are already in an active trade."));
            return;
        }
        if (isBusy(to)) {
            from.sendSystemMessage(Component.literal(to.getName().getString() + " is already in an active trade."));
            return;
        }
        if (!from.isAlive() || from.isSpectator()) {
            from.sendSystemMessage(Component.literal("You cannot send a trade request right now."));
            return;
        }
        if (!to.isAlive() || to.isSpectator()) {
            from.sendSystemMessage(Component.literal("Unable to trade with that player right now."));
            return;
        }

        long now = currentGameTime(from);
        long lastInvite = lastInviteByRequester.getOrDefault(from.getUUID(), Long.MIN_VALUE / 2L);
        long elapsed = now - lastInvite;
        if (elapsed >= 0L && elapsed < REQUEST_COOLDOWN_TICKS) {
            long remainingSeconds = Math.max(1L, (REQUEST_COOLDOWN_TICKS - elapsed + 19L) / 20L);
            from.sendSystemMessage(Component.literal("Please wait " + remainingSeconds + "s before sending another trade request."));
            return;
        }

        InviteKey key = new InviteKey(from.getUUID(), to.getUUID());
        invites.put(key, new PendingInvite(from.getUUID(), to.getUUID(), now, now));
        lastInviteByRequester.put(from.getUUID(), now);

        to.sendSystemMessage(inviteMessage(from.getName().getString()));
        from.sendSystemMessage(Component.literal("Trade invite sent to " + to.getName().getString() + "."));
    }

    public static void handleLookRequest(ServerPlayer actor, UUID targetId) {
        ServerPlayer target = actor.level().getServer().getPlayerList().getPlayer(targetId);
        if (target == null || target == actor || actor.level() != target.level()) {
            actor.sendSystemMessage(Component.literal("Unable to trade with that player right now."));
            return;
        }
        var eye = actor.getEyePosition();
        var end = eye.add(actor.getLookAngle().scale(3.25));
        if (actor.distanceToSqr(target) > 3.25 * 3.25
                || target.getBoundingBox().inflate(0.25).clip(eye, end).isEmpty()
                || !actor.hasLineOfSight(target)) {
            actor.sendSystemMessage(Component.literal("Look at a player within 3 blocks to trade."));
            return;
        }
        cleanupExpiredInvites(actor);
        if (invites.containsKey(new InviteKey(target.getUUID(), actor.getUUID()))) {
            acceptInvite(actor, target);
        } else {
            invite(actor, target);
        }
    }

    public static boolean acceptInvite(ServerPlayer accepter, ServerPlayer inviter) {
        if (accepter == null) return false;
        if (inviter == null) {
            accepter.sendSystemMessage(Component.literal("That trade inviter is no longer online."));
            return false;
        }

        if (!adventureAllowsTrade(accepter, inviter)) return false;
        InviteKey key = new InviteKey(inviter.getUUID(), accepter.getUUID());
        PendingInvite invite = invites.get(key);
        if (invite == null) {
            accepter.sendSystemMessage(Component.literal("No pending trade invite from " + inviter.getName().getString() + "."));
            return false;
        }
        if (invite.isExpired(currentGameTime(accepter))) {
            invites.remove(key);
            accepter.sendSystemMessage(Component.literal("Trade invite from " + inviter.getName().getString() + " has expired."));
            return false;
        }
        if (isBusy(inviter)) {
            invites.remove(key);
            accepter.sendSystemMessage(Component.literal(inviter.getName().getString() + " is already in an active trade."));
            return false;
        }
        if (isBusy(accepter)) {
            accepter.sendSystemMessage(Component.literal("You are already in an active trade."));
            return false;
        }
        if (!inviter.isAlive() || inviter.isSpectator() || !accepter.isAlive() || accepter.isSpectator()) {
            invites.remove(key);
            accepter.sendSystemMessage(Component.literal("Unable to start that trade right now."));
            return false;
        }

        if (!net.goui.cosmicdungeon.playerclass.dragoon.repair.RepairTransactions.beforeInventoryChange(inviter)
                || !net.goui.cosmicdungeon.playerclass.dragoon.repair.RepairTransactions.beforeInventoryChange(accepter)
                || !TradeCustody.beforeInventoryChange(inviter) || !TradeCustody.beforeInventoryChange(accepter)
                || inviter.level()!=accepter.level()
                || net.goui.cosmicdungeon.item.identity.ProtectedItemRecovery.scope(inviter)
                    !=net.goui.cosmicdungeon.item.identity.ProtectedItemRecovery.scope(accepter)
                || !CurrencyService.transactionsAllowed(inviter)||!CurrencyService.transactionsAllowed(accepter)) return false;
        invites.remove(key);
        removePendingInvitesInvolving(inviter.getUUID());
        removePendingInvitesInvolving(accepter.getUUID());

        TradeSession s = new TradeSession(inviter, accepter);
        sessions.put(inviter.getUUID(), s);
        sessions.put(accepter.getUUID(), s);
        if (!s.open()) {
            s.cancel("Unable to open trade");
            return false;
        }
        return true;
    }

    public static boolean denyInvite(ServerPlayer receiver, ServerPlayer requester) {
        if (receiver == null) return false;
        if (requester == null) {
            receiver.sendSystemMessage(Component.literal("No pending trade invite from that player."));
            return false;
        }

        cleanupExpiredInvites(receiver);

        InviteKey key = new InviteKey(requester.getUUID(), receiver.getUUID());
        PendingInvite invite = invites.remove(key);
        if (invite == null || invite.isExpired(currentGameTime(receiver))) {
            receiver.sendSystemMessage(Component.literal("No pending trade invite from " + requester.getName().getString() + "."));
            return false;
        }

        receiver.sendSystemMessage(Component.literal("Denied trade request from " + requester.getName().getString() + "."));
        requester.sendSystemMessage(Component.literal(receiver.getName().getString() + " denied your trade request."));
        return true;
    }

    public static TradeSession get(ServerPlayer p) {
        return p == null ? null : sessions.get(p.getUUID());
    }

    private static boolean adventureAllowsTrade(ServerPlayer actor, ServerPlayer other) {
        if (net.goui.cosmicdungeon.npc.tamsin.D1PartyService.tradingAllowed(actor)
                && net.goui.cosmicdungeon.npc.tamsin.D1PartyService.tradingAllowed(other)) return true;
        actor.sendSystemMessage(Component.literal("An adventure is starting. Trade again after entry."));
        return false;
    }

    /** The lobby owns unresolved peer/session dependencies across Start retries. Server thread only. */
    public static boolean endForAdventure(ServerPlayer player, Map<UUID, UUID> recoveryPeers) {
        if (player == null) return false;
        removePendingInvitesInvolving(player.getUUID());
        var session = get(player);
        if (session != null) {
            var otherId = player.getUUID().equals(session.a) ? session.b : session.a;
            // Remember before cancellation removes both indexes, even if recovery fails or disconnects.
            recoveryPeers.put(otherId, session.id());
            session.cancel("The group leader started the adventure");
        }
        boolean recovered = TradeCustody.beforeInventoryChange(player);
        var iterator = recoveryPeers.entrySet().iterator();
        while (iterator.hasNext()) {
            var dependency = iterator.next();
            var other = player.level().getServer().getPlayerList().getPlayer(dependency.getKey());
            if (other == null || TradeCustody.held(other)) { recovered = false; continue; }
            var current = get(other);
            // A different live trade can only open after old custody/transactions reconcile.
            // Do not cancel an outsider's subsequent unrelated trade while retrying this Start.
            boolean resolved = current != null && !current.id().equals(dependency.getValue())
                    || TradeCustody.beforeInventoryChange(other);
            if (resolved) iterator.remove(); else recovered = false;
        }
        return recovered;
    }

    public static boolean isBusy(ServerPlayer p) {
        return p != null && sessions.containsKey(p.getUUID());
    }

    public static void cancel(ServerPlayer p, String reason) {
        TradeSession s = get(p);
        if (s != null) {
            s.cancel(reason);
        } else if (p != null) {
            p.sendSystemMessage(Component.literal("No active trade to cancel."));
        }
    }

    public static void cleanupExpiredInvites(MinecraftServer server) {
        if (server == null) return;
        long now = server.overworld().getGameTime();
        invites.entrySet().removeIf(entry -> entry.getValue().isExpired(now));
    }

    public static void cleanupExpiredInvites(ServerPlayer player) {
        if (player == null) return;
        cleanupExpiredInvites(player.level().getServer());
    }

    public static void handleLogout(ServerPlayer player) {
        if (player == null) return;
        removePendingInvitesInvolving(player.getUUID());
        TradeSession session = get(player);
        if (session != null) {
            session.cancelBecausePlayerLeft(player);
        }
    }

    private static void removePendingInvitesInvolving(UUID playerId) {
        invites.entrySet().removeIf(entry -> entry.getValue().involves(playerId));
    }

    private static long currentGameTime(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        return server == null ? 0L : server.overworld().getGameTime();
    }

    private static Component inviteMessage(String requesterName) {
        Component acceptButton = Component.literal("[Accept Trade]").withStyle(
                Style.EMPTY.withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent.RunCommand("/trade accept " + requesterName))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal("Accept trade request from " + requesterName)))
        );
        Component denyButton = Component.literal("[Deny Trade]").withStyle(
                Style.EMPTY.withColor(ChatFormatting.RED)
                        .withClickEvent(new ClickEvent.RunCommand("/trade deny " + requesterName))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal("Deny trade request from " + requesterName)))
        );
        return Component.literal(requesterName + " wants to trade. ").append(acceptButton).append(" ").append(denyButton);
    }

    private record InviteKey(UUID inviterId, UUID receiverId) {}

    private record PendingInvite(UUID inviterId, UUID receiverId, long createdGameTime, long lastUpdatedGameTime) {
        boolean isExpired(long now) {
            return now - createdGameTime >= INVITE_EXPIRATION_TICKS;
        }

        boolean involves(UUID playerId) {
            return inviterId.equals(playerId) || receiverId.equals(playerId);
        }
    }

    public static final class TradeSession {
        private final UUID sessionId = UUID.randomUUID();
        private final UUID a;
        private final UUID b;
        private final SimpleContainer aOffer = new SimpleContainer(TradeMenu.OFFER_SLOTS);
        private final SimpleContainer bOffer = new SimpleContainer(TradeMenu.OFFER_SLOTS);
        private boolean ended;
        private boolean finalizing;
        private long aCurrency;
        private long bCurrency;
        private long offerRevision;
        private CompoundTag aAccepted, bAccepted;
        private final NonNullList<ItemStack> lastA = NonNullList.withSize(TradeMenu.OFFER_SLOTS, ItemStack.EMPTY);
        private final NonNullList<ItemStack> lastB = NonNullList.withSize(TradeMenu.OFFER_SLOTS, ItemStack.EMPTY);

        public TradeSession(ServerPlayer a, ServerPlayer b) {
            this.a = a.getUUID();
            this.b = b.getUUID();
            aOffer.addListener(container -> itemsChanged());
            bOffer.addListener(container -> itemsChanged());
        }
        public UUID id(){return sessionId;}
        public long offerRevision() { return offerRevision; }

        private static boolean updateSnapshot(SimpleContainer items, NonNullList<ItemStack> snapshot) {
            boolean changed = false;
            for (int slot = 0; slot < items.getContainerSize(); slot++) {
                ItemStack stack = items.getItem(slot);
                if (!ItemStack.matches(stack, snapshot.get(slot))) {
                    snapshot.set(slot, stack.copy());
                    changed = true;
                }
            }
            return changed;
        }

        private void itemsChanged() {
            if (ended || finalizing) return;
            boolean firstChanged = updateSnapshot(aOffer, lastA);
            boolean secondChanged = updateSnapshot(bOffer, lastB);
            if (firstChanged || secondChanged) {
                persistOffers();
                invalidateApprovals();
            }
        }

        private void persistOffers(){
            if(ended)return;var srv=server();if(srv==null)return;
            var left=srv.getPlayerList().getPlayer(a);if(left!=null)TradeCustody.capture(left);
            var right=srv.getPlayerList().getPlayer(b);if(right!=null)TradeCustody.capture(right);
        }

        public boolean contains(net.minecraft.world.entity.player.Player p) {
            UUID u = p.getUUID();
            return !ended && (u.equals(a) || u.equals(b));
        }

        public boolean isValidFor(net.minecraft.world.entity.player.Player p) {
            if (p == null || ended || !contains(p)) return false;
            MinecraftServer srv = p.level().getServer();
            if (srv == null) srv = server();
            if(srv==null)return false;
            var first=srv.getPlayerList().getPlayer(a);var second=srv.getPlayerList().getPlayer(b);
            return first!=null&&second!=null&&first.isAlive()&&second.isAlive()&&!first.isSpectator()&&!second.isSpectator()
                    &&first.level()==second.level()&&sessions.get(a)==this&&sessions.get(b)==this
                    &&net.goui.cosmicdungeon.item.identity.ProtectedItemRecovery.scope(first)
                        ==net.goui.cosmicdungeon.item.identity.ProtectedItemRecovery.scope(second);
        }

        public boolean canEditOffer(net.minecraft.world.entity.player.Player p) {
            return !finalizing && isValidFor(p);
        }

        public boolean canCancelFromMenuClose(ServerPlayer p) {
            return p != null && !ended && !finalizing && sessions.get(p.getUUID()) == this && contains(p);
        }

        public void cancelFromMenuClose(ServerPlayer p) {
            if (!canCancelFromMenuClose(p)) return;
            UUID otherId = p.getUUID().equals(a) ? b : a;
            cancel("Menu closed");
            MinecraftServer srv = p.level().getServer();
            ServerPlayer other = srv == null ? null : srv.getPlayerList().getPlayer(otherId);
            if (other != null) {
                other.sendSystemMessage(Component.literal("Trade cancelled: other player closed the menu"));
            }
        }

        public SimpleContainer getContainerFor(net.minecraft.world.entity.player.Player p, boolean own) {
            boolean isA = p.getUUID().equals(a);
            return own ? (isA ? aOffer : bOffer) : (isA ? bOffer : aOffer);
        }

        public boolean open() {
            MinecraftServer srv = server();
            if (srv == null || ended) {
                return false;
            }
            ServerPlayer sa = srv.getPlayerList().getPlayer(a);
            ServerPlayer sb = srv.getPlayerList().getPlayer(b);
            if (sa == null || sb == null) {
                return false;
            }
            TradeCustody.begin(sa,sessionId,b);TradeCustody.begin(sb,sessionId,a);
            sa.openMenu(new net.goui.cosmicdungeon.menu.SessionMenuProvider((id, inv, pl) -> new TradeMenu(id, inv, this), Component.literal("Trading with: " + sb.getName().getString())));
            sb.openMenu(new net.goui.cosmicdungeon.menu.SessionMenuProvider((id, inv, pl) -> new TradeMenu(id, inv, this), Component.literal("Trading with: " + sa.getName().getString())));
            if(!(sa.containerMenu instanceof TradeMenu ma)||!ma.belongsTo(this)
                    ||!(sb.containerMenu instanceof TradeMenu mb)||!mb.belongsTo(this))return false;
            persistOffers();
            syncAll("");
            sa.sendSystemMessage(Component.literal("Trade opened with " + sb.getName().getString() + "."));
            sb.sendSystemMessage(Component.literal("Trade opened with " + sa.getName().getString() + "."));
            return true;
        }

        private void invalidateApprovals() {
            boolean wasApproved = aAccepted != null || bAccepted != null;
            aAccepted = null;
            bAccepted = null;
            offerRevision++;
            syncAll(wasApproved ? "Offer changed. Review it and accept again." : "");
        }

        public void setCurrency(ServerPlayer p, long amt) {
            if (ended || finalizing || p == null || !contains(p)) return;
            if (!canEditOffer(p)) return;
            if (amt < 0L) amt = 0L;
            long balance = CurrencyService.getAvailableTrace(p);
            if (amt > balance) amt = balance;
            if (p.getUUID().equals(a)) {
                if (aCurrency == amt) return;
                aCurrency = amt;
            } else if (p.getUUID().equals(b)) {
                if (bCurrency == amt) return;
                bCurrency = amt;
            } else {
                return;
            }
            invalidateApprovals();
        }

        public void adjustCurrency(ServerPlayer p, String denominationId, int deltaCount) {
            if (ended || p == null || deltaCount == 0) return;
            CurrencyDenomination denomination = CurrencyDenomination.fromId(denominationId);
            if (denomination == null) return;
            long current;
            if (p.getUUID().equals(a)) current = aCurrency;
            else if (p.getUUID().equals(b)) current = bCurrency;
            else return;

            long deltaTrace;
            try {
                deltaTrace = Math.multiplyExact((long) deltaCount, denomination.traceValue());
            } catch (ArithmeticException ex) {
                deltaTrace = deltaCount > 0 ? Long.MAX_VALUE : Long.MIN_VALUE;
            }

            long adjusted;
            try {
                adjusted = Math.addExact(current, deltaTrace);
            } catch (ArithmeticException ex) {
                adjusted = deltaTrace > 0L ? Long.MAX_VALUE : Long.MIN_VALUE;
            }
            setCurrency(p, adjusted);
        }

        public void approve(ServerPlayer player, UUID displayedSession, long displayedRevision) {
            if (ended || finalizing || player == null || !sessionId.equals(displayedSession)
                    || get(player) != this || !(player.containerMenu instanceof TradeMenu menu) || !menu.belongsTo(this)) return;
            if (!isValidFor(player)) {
                cancel("The participants are no longer eligible to trade.");
                return;
            }
            // Recheck in-place mutations even when an external inventory writer bypassed setChanged().
            itemsChanged();
            if (displayedRevision != offerRevision) return;
            boolean first = a.equals(player.getUUID());
            if ((first ? aAccepted : bAccepted) != null) return;
            TradeCustody.capture(player);
            CompoundTag approved = approvedOffer(player);
            if (first) aAccepted = approved;
            else bAccepted = approved;
            if (aAccepted != null && bAccepted != null) finalizeTrade();
            else syncAll("");
        }

        private static CompoundTag approvedOffer(ServerPlayer player) {
            // The cursor stays with its owner. Changing it alone does not change the displayed trade.
            CompoundTag image = TradeCustody.read(player);
            image.remove("cursor");
            return image;
        }

        private void finalizeTrade() {
            if (finalizing || ended) return;
            finalizing = true;
            syncAll("Finalizing trade...");
            MinecraftServer srv = server();
            if (srv == null) {
                cancel("Server unavailable");
                return;
            }
            ServerPlayer sa = srv.getPlayerList().getPlayer(a);
            ServerPlayer sb = srv.getPlayerList().getPlayer(b);
            if (sa == null || sb == null) {
                cancel("Player offline");
                return;
            }

            persistOffers();
            if(!isValidFor(sa)||!(sa.containerMenu instanceof TradeMenu ma)||!ma.belongsTo(this)
                    ||!(sb.containerMenu instanceof TradeMenu mb)||!mb.belongsTo(this)
                    ||aAccepted==null||bAccepted==null||!aAccepted.equals(approvedOffer(sa))||!bAccepted.equals(approvedOffer(sb))){
                cancel("The accepted offer or session changed.");return;
            }
            if(!CurrencyService.transactionsAllowed(sa)||!CurrencyService.transactionsAllowed(sb)){
                cancel("Wait for the dungeon reset to finish.");return;
            }
            for (var offer : java.util.List.of(aOffer,bOffer)) {
                for (int slot=0;slot<offer.getContainerSize();slot++) {
                    var stack=offer.getItem(slot);
                    if(!stack.isEmpty() && !TradeItemTransfer.mayOffer(stack, offer == aOffer ? a : b)) {
                        cancel("A protected item cannot be traded."); return;
                    }
                }
            }
            var result=TradeFinalizationService.validate(aCurrency,bCurrency,
                    CurrencyService.getAvailableTrace(sa),CurrencyService.getAvailableTrace(sb),
                    CurrencyService.getAvailableCapacity(sa),CurrencyService.getAvailableCapacity(sb),
                    hasCapacityFor(sa,bOffer),hasCapacityFor(sb,aOffer));
            if(result!=TradeFinalizationService.Result.SUCCESS){cancel(result.toString());return;}
            boolean committed=TradeTransactions.decide(sa,sb,sessionId,aCurrency,bCurrency);
            // Custody stays unchanged until menus detach; reconciliation follows the saved decision.
            end();releaseOwner(sa);releaseOwner(sb);
            if(committed){sa.sendSystemMessage(Component.literal("Trade completed."));sb.sendSystemMessage(Component.literal("Trade completed."));}
        }

        private String lastDisplayStatus = "";
        public void refreshBalances(ServerPlayer viewer, net.goui.cosmicdungeon.menu.MenuBalanceRefresh refresh) {
            var srv = server();
            if (srv == null || ended || !isValidFor(viewer)) return;
            var other = srv.getPlayerList().getPlayer(viewer.getUUID().equals(a) ? b : a);
            if (other != null && refresh.changed(CurrencyService.getAvailableTrace(viewer), CurrencyService.getAvailableTrace(other))) {
                boolean left = viewer.getUUID().equals(a);
                syncTo(viewer, other, left ? aCurrency : bCurrency, left ? bCurrency : aCurrency,
                        left ? aAccepted != null : bAccepted != null, left ? bAccepted != null : aAccepted != null, lastDisplayStatus);
            }
        }
        private void syncAll(String statusMessage) {
            lastDisplayStatus = statusMessage == null ? "" : statusMessage;
            MinecraftServer srv = server();
            if (srv == null || ended) return;
            ServerPlayer sa = srv.getPlayerList().getPlayer(a);
            ServerPlayer sb = srv.getPlayerList().getPlayer(b);
            if (sa != null && sb != null) {
                syncTo(sa, sb, aCurrency, bCurrency, aAccepted != null, bAccepted != null, statusMessage);
                syncTo(sb, sa, bCurrency, aCurrency, bAccepted != null, aAccepted != null, statusMessage);
            }
        }

        private void syncTo(
                ServerPlayer self,
                ServerPlayer other,
                long selfOfferedTrace,
                long otherOfferedTrace,
                boolean selfApproved,
                boolean otherApproved,
                String statusMessage
        ) {
            if (!(self.containerMenu instanceof TradeMenu menu) || !menu.belongsTo(this)) return;
            menu.queueView(new TradePayloads.S2C_TradeState(
                    self.containerMenu.containerId,
                    sessionId,
                    self.getName().getString(),
                    other.getName().getString(),
                    CurrencyService.getAvailableTrace(self),
                    CurrencyService.getAvailableTrace(other),
                    selfOfferedTrace,
                    otherOfferedTrace,
                    offerRevision,
                    selfApproved,
                    otherApproved,
                    statusMessage == null ? "" : statusMessage
            ));
        }


        private boolean hasCapacityFor(ServerPlayer p, SimpleContainer src) {
            ItemStack[] simulated = new ItemStack[Math.min(36,p.getInventory().getContainerSize())];
            for (int i = 0; i < simulated.length; i++) {
                simulated[i] = p.getInventory().getItem(i).copy();
            }

            for (int i = 0; i < src.getContainerSize(); i++) {
                ItemStack remaining = TradeItemTransfer.forRecipient(src.getItem(i), src == aOffer ? a : b, p.getUUID());
                if (remaining.isEmpty()) continue;

                for (int slot = 0; slot < simulated.length && !remaining.isEmpty(); slot++) {
                    ItemStack existing = simulated[slot];
                    if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
                        int canMove = Math.min(remaining.getCount(), existing.getMaxStackSize() - existing.getCount());
                        if (canMove > 0) {
                            existing.grow(canMove);
                            remaining.shrink(canMove);
                        }
                    }
                }
                for (int slot = 0; slot < simulated.length && !remaining.isEmpty(); slot++) {
                    ItemStack existing = simulated[slot];
                    if (existing.isEmpty()) {
                        int canMove = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                        simulated[slot] = remaining.copyWithCount(canMove);
                        remaining.shrink(canMove);
                    }
                }
                if (!remaining.isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        private MinecraftServer server() {
            return ServerLifecycleHooks.getCurrentServer();
        }

        public void cancelBecausePlayerLeft(ServerPlayer departed) { cancel("Other player disconnected"); }

        public void cancel(String reason) {
            if(ended)return;persistOffers();syncAll("Trade cancelled: "+reason);
            var srv=server();markEnded();clear(aOffer);clear(bOffer);
            if(srv==null)return;
            for(UUID owner:java.util.List.of(a,b)){
                var player=srv.getPlayerList().getPlayer(owner);if(player==null)continue;
                releaseOwner(player);player.sendSystemMessage(Component.literal("Trade cancelled: "+reason));
            }
        }
        private void releaseOwner(ServerPlayer player){
            if(player.containerMenu instanceof TradeMenu menu&&menu.belongsTo(this)){
                menu.setCarried(ItemStack.EMPTY);player.closeContainer();
            }
            if(TradeCustody.reconcile(player)&&player.isAlive()&&!player.hasDisconnected())TradeCustody.claim(player);
        }
        private void end() {
            if(ended)return;markEnded();clear(aOffer);clear(bOffer);
        }

        private void markEnded() {
            ended = true;
            sessions.remove(a, this);
            sessions.remove(b, this);
        }

        private void clear(SimpleContainer c) {
            for (int i = 0; i < c.getContainerSize(); i++) {
                c.setItem(i, ItemStack.EMPTY);
            }
        }
    }
}
