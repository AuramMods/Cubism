package dev.cubism.client;

import dev.cubism.Cubism;
import dev.cubism.client.embeddium.FoldedSections;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;

@Mod.EventBusSubscriber(modid = Cubism.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class VoxyTerrainBatches {
    private VoxyTerrainBatches() {}

    @SubscribeEvent
    public static void connect(InterModEnqueueEvent event) {
        InterModComms.sendTo("voxy", "cubism_auxiliary_batch_v1", () -> FoldedSections.auxiliaryBatch());
    }
}
