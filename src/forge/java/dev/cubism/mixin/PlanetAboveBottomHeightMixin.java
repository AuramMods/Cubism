package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.worldgen.PlanetLayers;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.levelgen.VerticalAnchor$AboveBottom")
public abstract class PlanetAboveBottomHeightMixin implements PlanetLayers.Anchor {
    @Shadow @Final private int offset;

    @Inject(method = "resolveY", at = @At("RETURN"), cancellable = true)
    private void cubism$layerHeight(WorldGenerationContext context, CallbackInfoReturnable<Integer> ci) {
        var layers = ((PlanetLayers.Context)context).cubism$layers();
        if (layers != null) ci.setReturnValue(PlanetLayout.SURFACE_Y - layers.coreDepth() + offset);
    }

    @Override
    public int cubism$vanillaY() {
        return -64 + offset;
    }
}
