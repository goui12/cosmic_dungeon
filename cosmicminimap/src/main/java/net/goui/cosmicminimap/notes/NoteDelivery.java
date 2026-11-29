package net.goui.cosmicminimap.notes;

import net.goui.cosmicminimap.MapContext;
import net.goui.cosmicminimap.MapRuns;
import net.goui.cosmicminimap.MapSessionChangedEvent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Combine discoveries in one survey into bounded packets; creation/deletion of one name coalesces. */
@EventBusSubscriber(modid = "cosmicminimap")
public final class NoteDelivery {
    private static final Map<UUID, Pending> pending = new HashMap<>();

    static final class Pending {
        private final MapContext context;
        private final Map<String, NoteUpdate.Change> edits = new LinkedHashMap<>();

        Pending(MapContext context) { this.context = context; }
        void add(NoteUpdate.Change edit) { edits.put(MapNote.key(edit.name()), edit); }
        boolean empty() { return edits.isEmpty(); }

        NoteUpdate takePacket() {
            var changes = new ArrayList<NoteUpdate.Change>();
            int chars = 0;
            var it = edits.values().iterator();
            while (it.hasNext() && changes.size() < NoteUpdate.MAX_CHANGES) {
                var edit = it.next();
                int size = edit.name().length() + edit.text().orElse("").length();
                if (!changes.isEmpty() && chars + size > 8192) break;
                changes.add(edit);
                chars += size;
                it.remove();
            }
            return new NoteUpdate(context.runId(), context.dimensionId(), changes);
        }
    }

    static void send(ServerPlayer player, MapContext context, MapNote note, boolean deleted) {
        var key = player.getUUID();
        var batch = pending.get(key);
        if (batch == null || !batch.context.equals(context)) {
            batch = new Pending(context);
            pending.put(key, batch);
        }
        batch.add(NoteUpdate.Change.from(note, deleted));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void session(MapSessionChangedEvent event) { pending.remove(event.player().getUUID()); }

    @SubscribeEvent
    public static void flush(ServerTickEvent.Post event) {
        var it = pending.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            var batch = entry.getValue();
            var player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || MapRuns.current(player).filter(batch.context::equals).isEmpty()) {
                it.remove();
                continue;
            }
            PacketDistributor.sendToPlayer(player, batch.takePacket());
            if (batch.empty()) it.remove();
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { pending.remove(event.getEntity().getUUID()); }
    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { pending.clear(); }
}
