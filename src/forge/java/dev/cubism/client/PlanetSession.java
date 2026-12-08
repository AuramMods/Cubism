package dev.cubism.client;

import dev.cubism.Cubism;
import dev.cubism.network.PlanetLayouts;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID, value = Dist.CLIENT)
public final class PlanetSession {
    private PlanetSession() {}

    @SubscribeEvent
    public static void disconnected(ClientPlayerNetworkEvent.LoggingOut event) {
        PlanetLayouts.clearClient();
    }
}
