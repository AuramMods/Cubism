package dev.cubism.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cubism.client.PlanetRainColumns;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.time.PlanetTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelRenderer.class)
public abstract class PlanetRainColumnsMixin {
    @Shadow private ClientLevel level;
    @Shadow private void renderSnowAndRain(LightTexture light, float tick, double x, double y, double z) {
        throw new AssertionError();
    }

    @Unique private PlanetRainColumns cubism$rainColumns;
    @Unique private BlockPos.MutableBlockPos cubism$rainPosition;

    @ModifyVariable(method = "renderSnowAndRain", at = @At(value = "STORE", ordinal = 0), ordinal = 1)
    private float cubism$drawRainFaces(float rain, LightTexture light, float tick, double x, double y, double z) {
        if (rain <= 0 || cubism$rainColumns != null) return rain;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return rain;
        var view = layout.region(Mth.floor(x), Mth.floor(z));
        if (view == null) return rain;
        int radius = Minecraft.useFancyGraphics() ? 10 : 5;
        int across = Math.max(Math.abs(Mth.floor(x) - layout.offsetX(view)), Math.abs(Mth.floor(z)));
        if (view != Face.SPACE && across + radius < Math.min(layout.radius() - PlanetTime.EDGE_BLEND,
                Mth.floor(y) - layout.centerY())) return rain;

        // Each nested pass retains the current shader, biome precipitation, texture and per-face light.
        var cube = layout.toCube(view, new Vec3(x, y, z));
        try {
            for (Face face : Face.values()) {
                if (face == Face.SPACE) continue;
                var eye = layout.toStorage(face, cube);
                if (!PlanetRainColumns.reaches(layout, face, eye, radius)) continue;
                cubism$rainColumns = new PlanetRainColumns(layout, face, view, eye, radius);
                renderSnowAndRain(light, tick, eye.x, eye.y, eye.z);
            }
        } finally {
            cubism$rainColumns = null;
            cubism$rainPosition = null;
        }
        return 0;
    }

    @ModifyVariable(method = "renderSnowAndRain", at = @At("STORE"), ordinal = 0)
    private BlockPos.MutableBlockPos cubism$trackRainPosition(BlockPos.MutableBlockPos position) {
        if (cubism$rainColumns != null) cubism$rainPosition = position;
        return position;
    }

    // Read the height after other renderers have supplied it.
    @ModifyVariable(method = "renderSnowAndRain", at = @At(value = "STORE", ordinal = 0), index = 28)
    private int cubism$rainGround(int height) {
        return cubism$rainColumns == null ? height : cubism$rainColumns.ground(level, cubism$rainPosition, height);
    }

    @Unique
    private boolean cubism$cullRain(boolean enabled) {
        return enabled && cubism$rainColumns == null;
    }

    @Redirect(method = "renderSnowAndRain", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/vertex/BufferBuilder;vertex(DDD)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer cubism$foldRainVertex(BufferBuilder buffer, double x, double y, double z) {
        return cubism$rainColumns == null ? buffer.vertex(x, y, z) : cubism$rainColumns.vertex(buffer, x, y, z);
    }
}
