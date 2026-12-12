package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.time.PlanetTime;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class PlanetRainMixin {
    @Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true)
    private void cubism$rainAboveAtmosphere(float partialTick, CallbackInfoReturnable<Float> callback) {
        var level = (Level)(Object)this;
        float rain = callback.getReturnValueF();
        if (rain <= 0 || !level.isClientSide()) return;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        var game = Minecraft.getInstance();
        if (level != game.level) return;
        var camera = game.gameRenderer.getMainCamera();
        var block = camera.getBlockPosition();
        var face = layout.region(block.getX(), block.getZ());
        if (face == null) return;
        // Use the same rounded surface on both sides of a crossing, including the space strip.
        double distance = PlanetTime.surfaceNormal(layout, face, camera.getPosition()).length();
        double above = distance - PlanetTime.EDGE_BLEND - (layout.atmosphereTop() - layout.radius());
        if (above > 0) {
            double clear = Mth.smoothstep(Math.min(above / 20, 1));
            callback.setReturnValue((float)(rain * (1 - clear)));
        }
    }
}
