package dev.cubism.mixin;

import dev.cubism.client.PlanetCelestial;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelRenderer.class)
public abstract class PlanetSkyOrientationMixin {
    @Redirect(method = "renderSky", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private float cubism$twilightTime(ClientLevel level, float partialTick) {
        return PlanetCelestial.skyTime(level, partialTick);
    }

    @ModifyArg(method = "renderSky", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V"))
    private Quaternionf cubism$twilightHeading(Quaternionf heading) {
        var frame = PlanetCelestial.atCamera();
        if (frame == null) return heading;
        var sun = frame.light(1);
        return new Quaternionf().rotationZ((float)Math.atan2(-sun.z, -sun.x));
    }

    // The celestial stage applies a heading followed by a daily rotation to the sun, moon and stars.
    @ModifyArg(method = "renderSky", at = @At(value = "INVOKE", ordinal = 3,
        target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V"))
    private Quaternionf cubism$orientSky(Quaternionf heading) {
        var frame = PlanetCelestial.atCamera();
        return frame == null ? heading : frame.axes().getNormalizedRotation(new Quaternionf());
    }

    @ModifyArg(method = "renderSky", at = @At(value = "INVOKE", ordinal = 4,
        target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V"))
    private Quaternionf cubism$celestialTime(Quaternionf rotation) {
        return PlanetCelestial.atCamera() == null ? rotation : new Quaternionf();
    }
}
