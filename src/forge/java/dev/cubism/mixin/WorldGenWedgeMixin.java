package dev.cubism.mixin;

import dev.cubism.worldgen.IceFeaturePlacement;
import dev.cubism.worldgen.PlanetGenerator;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenWedgeMixin implements IceFeaturePlacement.Region {
    @Unique private IceFeaturePlacement cubism$iceFeature;

    @Inject(method = "ensureCanWrite", at = @At("HEAD"), cancellable = true)
    private void cubism$clipFeatures(BlockPos pos, CallbackInfoReturnable<Boolean> callback) {
        var level = ((WorldGenRegion)(Object)this).getLevel();
        if (level.getChunkSource().getGenerator() instanceof PlanetGenerator planet
            && !planet.canDecorate(pos)) {
            if (cubism$iceFeature != null) cubism$iceFeature.clip();
            callback.setReturnValue(false);
        }
    }

    @Override
    public boolean cubism$placeIceFeature(BooleanSupplier place) {
        if (cubism$iceFeature != null) return place.getAsBoolean();
        var placement = new IceFeaturePlacement();
        boolean placed;
        cubism$iceFeature = placement;
        try {
            placed = place.getAsBoolean();
        } finally {
            cubism$iceFeature = null;
        }
        return placed && placement.finish((WorldGenRegion)(Object)this);
    }

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void cubism$readPlannedIce(BlockPos pos, CallbackInfoReturnable<BlockState> callback) {
        if (cubism$iceFeature == null) return;
        BlockState state = cubism$iceFeature.getBlockState(pos);
        if (state != null) callback.setReturnValue(state);
    }

    // Vanilla has checked the region's write bounds here. Keep the chunk untouched until the feature finishes.
    @Inject(method = "setBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/WorldGenRegion;getChunk(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/chunk/ChunkAccess;"), cancellable = true)
    private void cubism$stageIce(BlockPos pos, BlockState state, int flags, int updateLimit, CallbackInfoReturnable<Boolean> callback) {
        if (cubism$iceFeature == null) return;
        if (!((WorldGenRegion)(Object)this).isOutsideBuildHeight(pos)) {
            cubism$iceFeature.setBlock(pos, state, flags, updateLimit);
        }
        callback.setReturnValue(true);
    }
}
