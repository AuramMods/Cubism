package dev.cubism.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.PlanetCelestial;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowMatrices", remap = false)
public abstract class PlanetShadowMatricesMixin {
    @Inject(method = "createBaselineModelViewMatrix", at = @At("HEAD"), cancellable = true)
    private static void cubism$lightView(PoseStack stack, float angle, float path, CallbackInfo ci) {
        var frame = PlanetCelestial.atCamera();
        if (frame == null) return;
        var rotation = frame.shadowRotation();
        stack.last().pose().identity().set(rotation).m32(-100);
        stack.last().normal().set(rotation);
        ci.cancel();
    }
}
