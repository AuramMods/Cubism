package dev.cubism.mixin;

import dev.cubism.worldgen.PlanetSea;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Aquifer.NoiseBasedAquifer.class, priority = 900)
public abstract class PlanetSeaAquiferMixin {
    @Shadow @Final private Aquifer.FluidPicker globalFluidPicker;
    @Shadow protected boolean shouldScheduleFluidUpdate;

    // Better Caves reads its liquid-region context from this aquifer during carving.
    @Inject(method = "computeSubstance", at = @At("RETURN"), cancellable = true)
    private void cubism$useColumnSea(DensityFunction.FunctionContext pos, double density, CallbackInfoReturnable<BlockState> ci) {
        if (!(globalFluidPicker instanceof PlanetSea.Picker planet)) return;
        BlockState original = ci.getReturnValue();
        BlockState corrected = planet.correct(pos, density, original);
        if (corrected != original) {
            shouldScheduleFluidUpdate |= !corrected.getFluidState().isEmpty();
            ci.setReturnValue(corrected);
        }
    }
}
