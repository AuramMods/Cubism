package dev.cubism.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.codecs.OptionalFieldCodec;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public interface PlanetGenerator {
    MapCodec<Face> SPAWN_FACE = setting("spawn_face", Direction.CODEC, Direction.UP)
        .xmap(direction -> Face.valueOf(direction.name()), face -> Direction.valueOf(face.name()));
    MapCodec<Boolean> FOLD_JIGSAWS = setting("fold_jigsaws", Codec.BOOL, false);

    static <A> MapCodec<A> setting(String name, Codec<A> codec, A fallback) {
        return new OptionalFieldCodec<A>(name, codec) {
            @Override
            public <T> DataResult<Optional<A>> decode(DynamicOps<T> ops, MapLike<T> input) {
                // DFU 6 otherwise treats a malformed saved setting as absent.
                T value = input.get(name);
                return value == null ? DataResult.success(Optional.empty()) : codec.parse(ops, value).map(Optional::of);
            }
        }.xmap(value -> value.orElse(fallback), value -> value.equals(fallback) ? Optional.empty() : Optional.of(value));
    }

    PlanetLayout layout();
    Face spawnFace();
    boolean foldJigsaws();

    default int terrainRounding() {
        return 0;
    }

    default ChunkPos arrivalChunk() {
        return new ChunkPos(layout().offsetX(spawnFace()) >> 4, 0);
    }

    default boolean emptyRegion(ChunkPos position) {
        var face = layout().region(position.getMiddleBlockX(), position.getMiddleBlockZ());
        return face == null || face == PlanetLayout.Face.SPACE;
    }

    default int firstOwnedY(ChunkPos bounds) {
        var face = layout().region(bounds.getMinBlockX(), bounds.getMinBlockZ());
        if (face == null || face == Face.SPACE) return Integer.MAX_VALUE;
        // The lowest owned cell is nearest the face axis on both horizontal axes.
        int x = Mth.clamp(layout().offsetX(face), bounds.getMinBlockX(), bounds.getMaxBlockX());
        int z = Mth.clamp(0, bounds.getMinBlockZ(), bounds.getMaxBlockZ());
        return layout().firstOwnedY(x, z);
    }

    default boolean intersectsWedge(ChunkAccess chunk) {
        return firstOwnedY(chunk.getPos()) < chunk.getMaxBuildHeight();
    }

    default boolean canDecorate(BlockPos pos) {
        return pos.getY() >= layout().firstOwnedY(pos.getX(), pos.getZ());
    }

    default void discardClippedStarts(ChunkAccess chunk, RandomState random) {
        chunk.getAllStarts().forEach((type, start) -> {
            if (start.isValid()) {
                StructureStart fitted = fitStart(start, chunk, random);
                if (fitted != start) chunk.setStartForStructure(type, fitted);
            }
        });
    }

    default StructureStart fitStart(StructureStart start, ChunkAccess chunk, RandomState random) {
        return containsStart(start, chunk, random) ? start : StructureStart.INVALID_START;
    }

    default boolean containsStart(StructureStart start, ChunkAccess chunk, RandomState random) {
        return contains(start.getBoundingBox(), start.getBoundingBox().minY());
    }

    default boolean contains(BoundingBox box, int floor) {
        var face = layout().region(box.minX(), box.minZ());
        if (face == null || face == PlanetLayout.Face.SPACE || layout().region(box.maxX(), box.maxZ()) != face) return false;
        return floor >= layout().firstOwnedY(box.minX(), box.minZ())
            && floor >= layout().firstOwnedY(box.minX(), box.maxZ())
            && floor >= layout().firstOwnedY(box.maxX(), box.minZ())
            && floor >= layout().firstOwnedY(box.maxX(), box.maxZ());
    }

    default CompletableFuture<ChunkAccess> fillVoidBiomes(RandomState random, StructureManager structures, ChunkAccess chunk) {
        var biome = structures.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.THE_VOID);
        chunk.fillBiomesFromNoise((x, y, z, sampler) -> biome, random.sampler());
        return CompletableFuture.completedFuture(chunk);
    }
}
