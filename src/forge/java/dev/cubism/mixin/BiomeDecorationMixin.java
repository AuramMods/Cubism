package dev.cubism.mixin;

import dev.cubism.worldgen.FeaturePlacement;
import dev.cubism.worldgen.PlanetGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChunkGenerator.class)
public abstract class BiomeDecorationMixin {
    @Redirect(method = "applyBiomeDecoration", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/placement/PlacedFeature;placeWithBiomeCheck(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean cubism$placeDecoration(PlacedFeature feature, WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos) {
        if (generator instanceof PlanetGenerator planet && level instanceof WorldGenRegion region) {
            return ((FeaturePlacement.Region)region).cubism$readDecoration(planet,
                () -> feature.placeWithBiomeCheck(level, generator, random, pos));
        }
        return feature.placeWithBiomeCheck(level, generator, random, pos);
    }
}
