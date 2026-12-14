package dev.cubism.client.compat.ftbchunks.mixin;

import dev.cubism.client.compat.ftbchunks.PlanetMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "art.arcane.auram.map.client.MapTileFadeRenderer", remap = false)
public abstract class MapTileFadeRendererMixin {
    @Inject(method = "draw", at = @At("HEAD"), cancellable = true)
    private static void cubism$useClippedOverview(CallbackInfoReturnable<Boolean> cir) {
        if (PlanetMap.current() != null) cir.setReturnValue(false);
    }
}
