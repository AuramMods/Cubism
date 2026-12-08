package dev.cubism.mixin;

import dev.cubism.seam.SeamLightStep;
import net.minecraft.core.Direction;
import net.minecraft.world.level.lighting.SkyLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyLightEngine.class)
public abstract class SkyLightSeamMixin {
    @Inject(method = "propagateFromEmptySections", at = @At("HEAD"), cancellable = true)
    private void cubism$emptySections(long node, Direction direction, int light, boolean increase, int count, CallbackInfo ci) {
        if (((SeamLightStep)this).cubism$turnedStep()) ci.cancel();
    }
}
