package dev.cubism.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.time.PlanetTime;
import java.lang.ref.WeakReference;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.irisshaders.iris.api.v0.IrisApi;

public final class PlanetLightmaps {
    private static final int SIZE = 16;
    private static final double ORBIT_START = 64;
    private static final double ORBIT_SPAN = 400;
    private static Face drawingFace;

    private final Map<Face, DynamicTexture> maps = new EnumMap<>(Face.class);
    private DynamicTexture atlas;
    private WeakReference<ClientLevel> level = new WeakReference<>(null);

    public interface Access {
        PlanetLightmaps cubism$lightmaps();
    }

    public static Face selectFace(Face face) {
        Face previous = drawingFace;
        drawingFace = face;
        return previous;
    }

    public static int terrainTexture(int cameraTexture) {
        if (drawingFace == null) return cameraTexture;
        var maps = active(Minecraft.getInstance().level);
        var texture = maps == null ? null : maps.maps.get(drawingFace);
        return texture == null ? cameraTexture : texture.getId();
    }

    public static int nativeAtlas(ClientLevel level) {
        var maps = active(level);
        return maps == null || maps.atlas == null ? 0 : maps.atlas.getId();
    }

    private static PlanetLightmaps active(ClientLevel level) {
        if (level == null) return null;
        var game = Minecraft.getInstance();
        var maps = ((Access) game.gameRenderer.lightTexture()).cubism$lightmaps();
        return maps.level.get() == level ? maps : null;
    }

    public static float orbitalBlend(PlanetLayout layout, Vec3 eye) {
        var face = layout.region(Mth.floor(eye.x), Mth.floor(eye.z));
        if (face == null) return 0;
        double altitude = PlanetTime.surfaceNormal(layout, face, eye).length() - PlanetTime.EDGE_BLEND;
        return (float) Mth.smoothstep(Mth.clamp((altitude - ORBIT_START) / ORBIT_SPAN, 0, 1));
    }

    public static float faceDaylight(ClientLevel level, Face face, Vec3 sun) {
        double elevation = face.rotate(new Vec3(0, 1, 0)).dot(sun);
        float clear = Mth.clamp(0.2F + 2 * (float) elevation, 0, 1);
        float rain = 1 - level.getRainLevel(1) * 5 / 16;
        float thunder = 1 - level.getThunderLevel(1) * 5 / 16;
        return 0.2F + 0.8F * clear * rain * thunder;
    }

    public static boolean usesShaderPack() {
        return ModList.get().isLoaded("oculus") && Oculus.active();
    }

    private static final class Oculus {
        static boolean active() {
            return IrisApi.getInstance().isShaderPackInUse();
        }
    }

    public DynamicTexture texture(Face face) {
        return maps.computeIfAbsent(face, unused -> newTexture(SIZE));
    }

    public void publish(ClientLevel level) {
        if (this.level.get() != level) this.level = new WeakReference<>(level);
    }

    public void publish(ClientLevel level, NativeImage cameraPixels) {
        if (ModList.get().isLoaded("voxy")) {
            if (atlas == null) atlas = newTexture(SIZE * (1 + Face.SPACE.ordinal()));
            var pixels = atlas.getPixels();
            // Row zero is the camera. The next six follow the storage-frame list sent to Voxy.
            copyTile(cameraPixels, pixels, 0);
            for (var entry : maps.entrySet()) {
                copyTile(entry.getValue().getPixels(), pixels, entry.getKey().ordinal() + 1);
            }
            atlas.upload();
        }
        publish(level);
    }

    private static DynamicTexture newTexture(int height) {
        var texture = new DynamicTexture(SIZE, height, false);
        texture.setFilter(true, false);
        return texture;
    }

    private static void copyTile(NativeImage source, NativeImage target, int row) {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                target.setPixelRGBA(x, y + row * SIZE, source.getPixelRGBA(x, y));
            }
        }
    }

    public void close() {
        publish(null);
        maps.values().forEach(DynamicTexture::close);
        maps.clear();
        if (atlas != null) {
            atlas.close();
            atlas = null;
        }
    }
}
