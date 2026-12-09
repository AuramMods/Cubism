package dev.cubism.mixin;

import dev.cubism.worldgen.NoisePlanetGenerator;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class PlanetBiomeFloorMixin {
    @Redirect(method = "doCreateBiomes", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/chunk/ChunkAccess;fillBiomesFromNoise(Lnet/minecraft/world/level/biome/BiomeResolver;Lnet/minecraft/world/level/biome/Climate$Sampler;)V"))
    private void cubism$fillBiomeColumn(ChunkAccess chunk, BiomeResolver resolver, Climate.Sampler sampler) {
        if ((Object)this instanceof NoisePlanetGenerator generator) {
            // A section of padding keeps the actual climate available to neighboring caves and aquifers.
            int minY = Math.floorDiv(generator.firstOwnedY(chunk.getPos()) - 16, 16) * 16;
            if (minY > chunk.getMinBuildHeight()) {
                int floor = QuartPos.fromBlock(Math.min(minY, chunk.getMaxBuildHeight() - 1));
                @SuppressWarnings("unchecked")
                Holder<Biome>[] lowest = (Holder<Biome>[])new Holder<?>[16];
                chunk.fillBiomesFromNoise((x, y, z, climate) -> {
                    if (y > floor) return resolver.getNoiseBiome(x, y, z, climate);
                    int column = (x & 3) | (z & 3) << 2;
                    if (lowest[column] == null) lowest[column] = resolver.getNoiseBiome(x, floor, z, climate);
                    return lowest[column];
                }, sampler);
                return;
            }
        }
        chunk.fillBiomesFromNoise(resolver, sampler);
    }
}
