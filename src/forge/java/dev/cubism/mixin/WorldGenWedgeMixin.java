package dev.cubism.mixin;

import dev.cubism.worldgen.FeaturePlacement;
import dev.cubism.worldgen.PlanetGenerator;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenWedgeMixin implements FeaturePlacement.Region {
    @Unique private PlanetGenerator cubism$decoration;
    @Unique private FeaturePlacement cubism$feature;

    @Override
    public boolean cubism$readDecoration(PlanetGenerator planet, BooleanSupplier place) {
        var previous = cubism$decoration;
        cubism$decoration = planet;
        try {
            return place.getAsBoolean();
        } finally {
            cubism$decoration = previous;
        }
    }

    @Unique
    private boolean cubism$outsideDecorationWedge(BlockPos pos) {
        return cubism$decoration != null && pos.getY() < cubism$decoration.layout().firstOwnedY(pos.getX(), pos.getZ());
    }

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
        BlockState state = cubism$feature == null ? null : cubism$feature.getBlockState(pos);
        if (state != null) {
            callback.setReturnValue(state);
        } else if (cubism$outsideDecorationWedge(pos)) {
            boolean stone = !((WorldGenRegion)(Object)this).isOutsideBuildHeight(pos)
                && cubism$decoration.layout().insideTerrainContour(pos, cubism$decoration.terrainRounding());
            if (stone && cubism$feature != null) cubism$feature.readVirtualStone(pos);
            callback.setReturnValue((stone ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }
    }

    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void cubism$readFeatureFluid(BlockPos pos, CallbackInfoReturnable<FluidState> callback) {
        BlockState state = cubism$feature == null ? null : cubism$feature.getBlockState(pos);
        if (state != null) callback.setReturnValue(state.getFluidState());
        else if (cubism$outsideDecorationWedge(pos)) callback.setReturnValue(Fluids.EMPTY.defaultFluidState());
    }

    @Inject(method = "getBlockEntity", at = @At("HEAD"), cancellable = true)
    private void cubism$readFeatureEntity(BlockPos pos, CallbackInfoReturnable<BlockEntity> callback) {
        BlockState state = cubism$feature == null ? null : cubism$feature.getBlockState(pos);
        if (state != null) callback.setReturnValue(cubism$feature.getBlockEntity(pos, state));
        else if (cubism$outsideDecorationWedge(pos)) callback.setReturnValue(null);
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
