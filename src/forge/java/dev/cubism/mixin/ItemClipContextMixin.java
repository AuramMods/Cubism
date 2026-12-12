package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import dev.cubism.seam.PlanetItemClip;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClipContext.class)
public abstract class ItemClipContextMixin implements PlanetItemClip {
    @Shadow public abstract VoxelShape getBlockShape(BlockState state, BlockGetter reader, BlockPos pos);
    @Shadow public abstract VoxelShape getFluidShape(FluidState state, BlockGetter reader, BlockPos pos);
    @Unique private boolean cubism$foldItemShapes;

    @Override
    public void cubism$foldShapes() {
        cubism$foldItemShapes = true;
    }

    @Inject(method = "getBlockShape", at = @At("HEAD"), cancellable = true)
    private void cubism$itemBlockShape(BlockState state, BlockGetter reader, BlockPos pos,
                                       CallbackInfoReturnable<VoxelShape> callback) {
        var owner = cubism$loadedTarget(reader, pos);
        if (owner == null) return;
        var shape = getBlockShape(reader.getBlockState(owner.pos()), reader, owner.pos());
        callback.setReturnValue(SeamStates.rotateShape(shape, owner.to(), owner.from()));
    }

    @Inject(method = "getFluidShape", at = @At("HEAD"), cancellable = true)
    private void cubism$itemFluidShape(FluidState state, BlockGetter reader, BlockPos pos,
                                       CallbackInfoReturnable<VoxelShape> callback) {
        var owner = cubism$loadedTarget(reader, pos);
        if (owner == null) return;
        // The height of a fluid surface is measured along its owning face's up axis.
        var shape = getFluidShape(reader.getFluidState(owner.pos()), reader, owner.pos());
        callback.setReturnValue(SeamStates.rotateShape(shape, owner.to(), owner.from()));
    }

    @Unique
    private PlanetInteraction.Target cubism$loadedTarget(BlockGetter reader, BlockPos pos) {
        if (!cubism$foldItemShapes || !(reader instanceof Level level)) return null;
        var owner = PlanetInteraction.foldedTarget(level, pos);
        if (owner == null || level.isOutsideBuildHeight(owner.pos())) return null;
        return level.getChunkSource().getChunkNow(owner.pos().getX() >> 4, owner.pos().getZ() >> 4) == null ? null : owner;
    }
}
