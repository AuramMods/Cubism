package dev.cubism.mixin;

import dev.cubism.worldgen.FeaturePlacement;
import dev.cubism.worldgen.PlanetGenerator;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenWedgeMixin implements FeaturePlacement.Region {
    @Unique private FeaturePlacement cubism$feature;

    @Inject(method = "ensureCanWrite", at = @At("HEAD"), cancellable = true)
    private void cubism$clipFeatures(BlockPos pos, CallbackInfoReturnable<Boolean> callback) {
        var level = ((WorldGenRegion)(Object)this).getLevel();
        if (level.getChunkSource().getGenerator() instanceof PlanetGenerator planet
            && !planet.canDecorate(pos)) {
            if (cubism$feature != null) cubism$feature.clip();
            callback.setReturnValue(false);
        }
    }

    @Override
    public boolean cubism$placeWholeFeature(BooleanSupplier place) {
        if (cubism$feature != null) return place.getAsBoolean();
        var placement = new FeaturePlacement();
        boolean placed;
        cubism$feature = placement;
        try {
            placed = place.getAsBoolean();
        } finally {
            cubism$feature = null;
        }
        return placed && placement.finish((WorldGenRegion)(Object)this);
    }

    @Override
    public boolean cubism$deferFeatureUpdates(Runnable update) {
        if (cubism$feature == null) return false;
        cubism$feature.deferUpdates(update);
        return true;
    }

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void cubism$readFeatureBlock(BlockPos pos, CallbackInfoReturnable<BlockState> callback) {
        if (cubism$feature == null) return;
        BlockState state = cubism$feature.getBlockState(pos);
        if (state != null) callback.setReturnValue(state);
    }

    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void cubism$readFeatureFluid(BlockPos pos, CallbackInfoReturnable<FluidState> callback) {
        if (cubism$feature == null) return;
        BlockState state = cubism$feature.getBlockState(pos);
        if (state != null) callback.setReturnValue(state.getFluidState());
    }

    @Inject(method = "getBlockEntity", at = @At("HEAD"), cancellable = true)
    private void cubism$readFeatureEntity(BlockPos pos, CallbackInfoReturnable<BlockEntity> callback) {
        if (cubism$feature == null) return;
        BlockState state = cubism$feature.getBlockState(pos);
        if (state != null) callback.setReturnValue(cubism$feature.getBlockEntity(pos, state));
    }

    // Vanilla has checked the region's write bounds here. Keep the chunk untouched until the feature finishes.
    @Inject(method = "setBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/WorldGenRegion;getChunk(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/chunk/ChunkAccess;"), cancellable = true)
    private void cubism$stageFeatureBlock(BlockPos pos, BlockState state, int flags, int updateLimit, CallbackInfoReturnable<Boolean> callback) {
        if (cubism$feature == null) return;
        if (!((WorldGenRegion)(Object)this).isOutsideBuildHeight(pos)) {
            cubism$feature.setBlock(pos, state, flags, updateLimit);
        }
        callback.setReturnValue(true);
    }
}
