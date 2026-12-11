package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PathNavigationRegion.class)
public abstract class PathNavigationRegionMixin {
    @Shadow @Final protected Level level;

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void cubism$readFoldedBlock(BlockPos pos, CallbackInfoReturnable<BlockState> result) {
        // The path region only contains chunks near the mob in storage space.
        if (PlanetInteraction.foldedTarget(level, pos) != null) result.setReturnValue(level.getBlockState(pos));
    }

    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void cubism$readFoldedFluid(BlockPos pos, CallbackInfoReturnable<FluidState> result) {
        if (PlanetInteraction.foldedTarget(level, pos) != null) result.setReturnValue(level.getFluidState(pos));
    }
}
