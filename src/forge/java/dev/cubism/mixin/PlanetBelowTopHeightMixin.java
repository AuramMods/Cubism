package dev.cubism.mixin;

import dev.cubism.worldgen.PlanetLayers;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.levelgen.VerticalAnchor$BelowTop")
public abstract class PlanetBelowTopHeightMixin implements PlanetLayers.Anchor {
    @Shadow @Final private int offset;

    @Inject(method = "resolveY", at = @At("RETURN"), cancellable = true)
    private void cubism$layerHeight(WorldGenerationContext context, CallbackInfoReturnable<Integer> ci) {
        var layers = ((PlanetLayers.Context)context).cubism$layers();
        if (layers != null) ci.setReturnValue(layers.storageY(319 - offset));
    }

    @Override
    public int cubism$vanillaY() {
        return 319 - offset;
    }
}
