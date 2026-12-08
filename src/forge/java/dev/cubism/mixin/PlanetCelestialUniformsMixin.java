package dev.cubism.mixin;

import dev.cubism.client.PlanetCelestial;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CelestialUniforms", remap = false)
public abstract class PlanetCelestialUniformsMixin {
    @Inject(method = "getSunAngle", at = @At("HEAD"), cancellable = true)
    private static void cubism$localAngle(CallbackInfoReturnable<Float> cir) {
        var frame = PlanetCelestial.atCamera();
        if (frame != null) cir.setReturnValue(frame.localPhase());
    }

    @Inject(method = "getCelestialPositionInWorldSpace", at = @At("HEAD"), cancellable = true)
    private void cubism$worldLight(float height, CallbackInfoReturnable<Vector4f> cir) {
        var frame = PlanetCelestial.atCamera();
        if (frame != null) cir.setReturnValue(new Vector4f(frame.light(height), 0));
    }

    // Oculus has the active pass's model-view here, before it rotates into vanilla's sky frame.
    @Inject(method = "getCelestialPosition", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lorg/joml/Matrix4f;rotate(Lorg/joml/Quaternionfc;)Lorg/joml/Matrix4f;"),
        locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
    private void cubism$viewLight(float height, CallbackInfoReturnable<Vector4f> cir, Vector4f position, Matrix4f modelView) {
        var frame = PlanetCelestial.atCamera();
        if (frame != null) cir.setReturnValue(modelView.transform(new Vector4f(frame.light(height), 0)));
    }
}
