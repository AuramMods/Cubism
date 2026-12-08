package dev.cubism.client;

import com.mojang.datafixers.util.Pair;
import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import org.joml.Matrix4d;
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
        var result = new ArrayList<Pair<AABB, Matrix4dc>>();
        for (Face face : Face.values()) {
            int offset = layout.offsetX(face);
            int half = face == Face.SPACE ? PlanetLayout.SPACE_HALF : layout.spacing() / 2;
            int minX = offset - half + (face == Face.SPACE ? 1 : 0);
            var bounds = new AABB(minX, bottom, 1 - half,
                offset + half, top, half);
            var origin = layout.toCube(face, Vec3.ZERO);
            var x = face.rotate(new Vec3(1, 0, 0));
            var y = face.rotate(new Vec3(0, 1, 0));
            var z = face.rotate(new Vec3(0, 0, 1));
            var matrix = new Matrix4d(x.x, x.y, x.z, 0, y.x, y.y, y.z, 0, z.x, z.y, z.z, 0,
                origin.x, origin.y, origin.z, 1);
            result.add(Pair.of(bounds, matrix));
        }
        cached = new Cached(layout, bottom, top, List.copyOf(result));
        return cached.frames;
    }
}
