package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomState;

public interface PlanetGenerator {
    PlanetLayout layout();

    default boolean emptyRegion(ChunkPos position) {
        var face = layout().region(position.getMiddleBlockX(), position.getMiddleBlockZ());
        return face == null || face == PlanetLayout.Face.SPACE;
    }

    default CompletableFuture<ChunkAccess> fillVoidBiomes(RandomState random, StructureManager structures, ChunkAccess chunk) {
        var biome = structures.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.THE_VOID);
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> biome, random.sampler());
        return CompletableFuture.completedFuture(chunk);
    }
}
