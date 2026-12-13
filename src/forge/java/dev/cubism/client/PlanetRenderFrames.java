package dev.cubism.client;

import com.mojang.datafixers.util.Pair;
import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import org.joml.Matrix4dc;

@Mod.EventBusSubscriber(modid = Cubism.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PlanetRenderFrames {
    private record Cached(PlanetLayout layout, int bottom, int top, List<Pair<AABB, Matrix4dc>> frames) {}
    private static Cached cached;

    private PlanetRenderFrames() {}

    @SubscribeEvent
    public static void connect(InterModEnqueueEvent event) {
        Function<ClientLevel, List<Pair<AABB, Matrix4dc>>> frames = PlanetRenderFrames::frames;
        InterModComms.sendTo("voxy", "cubism_storage_frames_v1", () -> frames);
        ToIntFunction<ClientLevel> lightmapAtlas = PlanetLightmaps::nativeAtlas;
        InterModComms.sendTo("voxy", "cubism_native_lightmap_atlas_v1", () -> lightmapAtlas);
        InterModComms.sendTo("auram", "cubism_storage_frames_v1", () -> frames);
        InterModComms.sendTo("auramphoton_compat", "cubism_storage_frames_v1", () -> frames);
    }

    // Storage regions and their rigid transforms into one physical block grid. Camera altitude
    // is unrestricted, including when the player observes the terrain from the space strip.
    private static List<Pair<AABB, Matrix4dc>> frames(ClientLevel level) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return List.of();
        int bottom = level.getMinBuildHeight(), top = level.getMaxBuildHeight();
        var previous = cached;
        if (previous != null && previous.layout.equals(layout) && previous.bottom == bottom && previous.top == top) {
            return previous.frames;
        }
        cached = new Cached(layout, bottom, top, layout.storageFrames(bottom, top));
        return cached.frames;
    }
}
