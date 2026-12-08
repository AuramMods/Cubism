package dev.cubism.mixin;

import dev.cubism.client.PlanetCelestial;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LevelRenderer.class)
public abstract class PlanetSkyOrientationMixin {
    @ModifyArg(method = "renderSky", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/DimensionSpecialEffects;getSunriseColor(FF)[F"), index = 0)
    private float cubism$twilightTime(float time) {
        var frame = PlanetCelestial.atCamera();
        return frame == null ? time : frame.skyTime();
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
