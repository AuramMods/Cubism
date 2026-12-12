package dev.cubism.mixin;

import dev.cubism.worldgen.FeaturePlacement;
import dev.cubism.worldgen.PlanetGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Feature.class)
public abstract class WorldGenFeatureMixin {
    @Redirect(method = "place(Lnet/minecraft/world/level/levelgen/feature/configurations/FeatureConfiguration;Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/feature/Feature;place(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z"))
    private <C extends FeatureConfiguration> boolean cubism$placeWholeFeature(Feature<C> feature, FeaturePlaceContext<C> context) {
        if ((feature == Feature.ICEBERG || feature == Feature.ICE_SPIKE || feature == Feature.TREE
            || feature == Feature.LAKE || feature == Feature.MONSTER_ROOM)
            && context.chunkGenerator() instanceof PlanetGenerator && context.level() instanceof WorldGenRegion region) {
            return ((FeaturePlacement.Region)region).cubism$placeWholeFeature(() -> feature.place(context));
        }
        return feature.place(context);
    }

    @Redirect(method = "markAboveForPostProcessing",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;markPosForPostprocessing(Lnet/minecraft/core/BlockPos;)V"))
    private void cubism$deferPostProcessing(ChunkAccess chunk, BlockPos pos, WorldGenLevel level, BlockPos origin) {
        if (level instanceof WorldGenRegion region) {
            // Vanilla reuses a mutable position while checking the blocks above the excavation.
            BlockPos markedPos = pos.immutable();
            if (((FeaturePlacement.Region)region).cubism$deferFeatureUpdates(
                () -> chunk.markPosForPostprocessing(markedPos))) return;
        }
        chunk.markPosForPostprocessing(pos);
    }
}
