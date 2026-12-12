package net.goui.cosmicminimap;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod("cosmicminimap")
public final class CosmicMinimap {
    public CosmicMinimap(IEventBus bus) {
        net.goui.cosmicminimap.discovery.DiscoveryGameTests.register(bus);
        net.goui.cosmicminimap.notes.MapNoteGameTests.register(bus);
        if (FMLLoader.getCurrent().getDist() == Dist.CLIENT) {
            net.goui.cosmicminimap.client.MapClientControls.register(bus);
        }
        bus.addListener((RegisterPayloadHandlersEvent e) ->
                e.registrar("1").playToClient(MapSessionPayload.TYPE, MapSessionPayload.CODEC)
                        .playToClient(PartyPositions.TYPE, PartyPositions.CODEC));
    }
}
