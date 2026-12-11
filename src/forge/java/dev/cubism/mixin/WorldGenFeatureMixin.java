package dev.cubism.mixin;

import dev.cubism.worldgen.FeaturePlacement;
import dev.cubism.worldgen.PlanetGenerator;
import net.minecraft.server.level.WorldGenRegion;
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
        if ((feature == Feature.ICEBERG || feature == Feature.ICE_SPIKE || feature == Feature.TREE)
            && context.chunkGenerator() instanceof PlanetGenerator && context.level() instanceof WorldGenRegion region) {
            return ((FeaturePlacement.Region)region).cubism$placeWholeFeature(() -> feature.place(context));
        }
        return feature.place(context);
    }
}
