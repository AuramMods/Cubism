package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.mixin.SinglePoolElementTemplateAccess;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

final class PlanetJigsawFolds {
    private static final int REFERENCE_CHUNKS = 8;

    @FunctionalInterface
    interface Generation {
        void create(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager structures,
                    ChunkAccess chunk, StructureTemplateManager templates);
    }

    private record Crossing(SurfaceFold fold, List<StructurePiece> source, List<StructurePiece> destination) {}

    static void createStarts(PlanetGenerator planet, RegistryAccess registries, ChunkGeneratorStructureState state,
                             StructureManager structures, ChunkAccess chunk, StructureTemplateManager templates,
                             Generation vanilla) {
        boolean ownsTerrain = planet.intersectsWedge(chunk);
        if (ownsTerrain) vanilla.create(registries, state, structures, chunk, templates);
        if (planet instanceof NoisePlanetGenerator noise && noise.foldMineshafts()) {
            PlanetMineshafts.createStarts(noise, registries, state, structures, chunk, templates, vanilla);
        }
        if (!planet.foldJigsaws()) {
            if (ownsTerrain) planet.discardClippedStarts(chunk, state.randomState());
            return;
        }

        ChunkPos host = chunk.getPos();
        PlanetLayout layout = planet.layout();
        Face face = layout.region(host.getMiddleBlockX(), host.getMiddleBlockZ());
        if (face == null || face == Face.SPACE) return;
        var starts = new HashMap<>(chunk.getAllStarts());
        starts.replaceAll((type, start) -> {
            if (!start.isValid() || start.getPieces().stream().anyMatch(piece ->
                piece instanceof JigsawPlacementClip clip && clip.cubism$clip() != null)) return start;
            JigsawTerrain terrain = terrainFor(planet, start, chunk, state.randomState());
            Crossing crossing = split(planet, face, start, templates, terrain);
            if (crossing != null) return new StructureStart(type, host, start.getReferences(), new PiecesContainer(crossing.source()));
            // Terrain adaptation expands a start's bounds beyond its actual templates.
            if (terrain != null && start.getPieces().stream().allMatch(piece -> fits(planet, piece.getBoundingBox(), host))) return start;
            return planet.fitStart(start, chunk, state.randomState());
        });

        var middle = new BlockPos(host.getMiddleBlockX(), PlanetLayout.SURFACE_Y, host.getMiddleBlockZ());
        for (Direction edge : Direction.Plane.HORIZONTAL) {
            var inverse = new SurfaceFold(layout, face, edge);
            Face sourceFace = inverse.to();
            ChunkPos source = new ChunkPos(inverse.apply(middle));
            if (!startsOnFace(layout, sourceFace, source) || !hasJigsawAt(state, source)) continue;
            // The source strip cannot be read by this chunk's generation task. Recreate its starts with the same seed
            // and registry state, and save the part owned by this strip in the local start map.
            var sourceChunk = new ProtoChunk(source, UpgradeData.EMPTY, chunk.getHeightAccessorForGeneration(),
                registries.registryOrThrow(Registries.BIOME), null);
            if (!planet.intersectsWedge(sourceChunk)) continue;
            vanilla.create(registries, state, structures, sourceChunk, templates);
            sourceChunk.getAllStarts().forEach((type, start) -> {
                var terrain = terrainFor(planet, start, sourceChunk, state.randomState());
                Crossing crossing = split(planet, sourceFace, start, templates, terrain);
                if (crossing != null && crossing.fold().to() == face) append(starts, type, host, source, crossing.destination());
            });
        }
        if (!starts.equals(chunk.getAllStarts())) chunk.setAllStarts(starts);
    }

    static boolean startsOnFace(PlanetLayout layout, Face face, ChunkPos pos) {
        int x = pos.getMinBlockX() - layout.offsetX(face);
        int z = pos.getMinBlockZ();
        int radius = layout.radius();
        // A jigsaw starts at the chunk corner. A corner past the face would project its start back into the neighbor.
        return x >= -radius && x < radius && z >= -radius && z < radius;
    }

    private static boolean hasJigsawAt(ChunkGeneratorStructureState state, ChunkPos pos) {
        for (var holder : state.possibleStructureSets()) {
            var set = holder.value();
            if (set.structures().stream().anyMatch(entry -> isJigsaw(entry.structure().value()))
                && set.placement().isStructureChunk(state, pos.x, pos.z)) return true;
        }
        return false;
    }

    private static boolean isJigsaw(Structure type) {
        return type.getClass() == JigsawStructure.class;
    }

    @Nullable
    private static JigsawTerrain terrainFor(PlanetGenerator planet, StructureStart start, LevelHeightAccessor heights, RandomState random) {
        if (start.isValid() && start.getStructure() instanceof JigsawTerrain.Projected projected && projected.cubism$projectsToTerrain()) {
            return JigsawTerrain.forStart((ChunkGenerator)planet, heights, random, start.getChunkPos());
        }
        return null;
    }

    private static void append(Map<Structure, StructureStart> starts, Structure type, ChunkPos host, ChunkPos source,
                               List<StructurePiece> pieces) {
        StructureStart start = starts.get(type);
        if (start == null || !start.isValid()) {
            starts.put(type, new StructureStart(type, host, 0, new PiecesContainer(pieces)));
        } else {
            if (start.getPieces().stream().anyMatch(piece ->
                piece instanceof JigsawPlacementClip clip && source.equals(clip.cubism$foldSource()))) return;
            var combined = new ArrayList<>(start.getPieces());
            combined.addAll(pieces);
            starts.put(type, new StructureStart(type, host, start.getReferences(), new PiecesContainer(combined)));
        }
    }

    @Nullable
    private static Crossing split(PlanetGenerator planet, Face face, StructureStart start, StructureTemplateManager templates,
                                  @Nullable JigsawTerrain terrain) {
        PlanetLayout layout = planet.layout();
        if (!start.isValid() || !isJigsaw(start.getStructure()) || !startsOnFace(layout, face, start.getChunkPos())) return null;
        var pieces = start.getPieces();
        BoundingBox box = BoundingBox.encapsulatingBoxes(pieces.stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
        SurfaceFold fold = null;
        for (Direction edge : Direction.Plane.HORIZONTAL) {
            var candidate = terrain == null ? new SurfaceFold(layout, face, edge) : terrain.fold(edge);
            if (!candidate.crosses(box)) continue;
            if (fold != null) return null;
            fold = candidate;
        }
        if (fold == null) return null;

        ChunkPos origin = start.getChunkPos();
        // The storage anchor is the nominal fold so its owner can find the source before generating the village.
        var nominal = new SurfaceFold(layout, face, fold.edge());
        ChunkPos host = new ChunkPos(nominal.apply(new BlockPos(origin.getMiddleBlockX(), PlanetLayout.SURFACE_Y, origin.getMiddleBlockZ())));
        var source = new ArrayList<StructurePiece>();
        var destination = new ArrayList<StructurePiece>();
        for (StructurePiece piece : pieces) {
            if (piece.getClass() != PoolElementStructurePiece.class) return null;
            var jigsaw = (PoolElementStructurePiece)piece;
            var kept = fold.slice(piece.getBoundingBox(), true);
            var moved = fold.slice(piece.getBoundingBox(), false);
            // Neighboring faces have different up axes. A tall room split here would open a gap above the hinge.
            if (kept != null && moved != null && jigsaw.getElement().getBoundingBox(templates,
                jigsaw.getPosition(), jigsaw.getRotation()).getYSpan() > 3) return null;
            boolean grade = terrain != null && kept != null && moved != null && isStreet(jigsaw);
            if (kept != null) {
                if (!fits(planet, kept, origin)) return null;
                source.add(copy(jigsaw, kept, fold, templates, null, grade));
            }
            if (moved != null) {
                var target = fold.apply(moved);
                if (!fits(planet, target, host)) return null;
                destination.add(copy(jigsaw, target, fold, templates, origin, grade));
            }
        }
        return source.isEmpty() || destination.isEmpty() ? null : new Crossing(fold, source, destination);
    }

    private static boolean isStreet(PoolElementStructurePiece piece) {
        if (!(piece.getElement() instanceof SinglePoolElement element)
            || element.getProjection() != StructureTemplatePool.Projection.TERRAIN_MATCHING) return false;
        return ((SinglePoolElementTemplateAccess)element).cubism$template().left().filter(id -> "minecraft".equals(id.getNamespace())
            && id.getPath().startsWith("village/") && id.getPath().contains("/streets/")).isPresent();
    }

    private static boolean fits(PlanetGenerator planet, BoundingBox box, ChunkPos host) {
        return planet.contains(box, box.minY()) && planet.canDecorate(new BlockPos(box.minX(), box.minY(), box.minZ()))
            && Math.abs((box.minX() >> 4) - host.x) <= REFERENCE_CHUNKS && Math.abs((box.maxX() >> 4) - host.x) <= REFERENCE_CHUNKS
            && Math.abs((box.minZ() >> 4) - host.z) <= REFERENCE_CHUNKS && Math.abs((box.maxZ() >> 4) - host.z) <= REFERENCE_CHUNKS;
    }

    private static PoolElementStructurePiece copy(PoolElementStructurePiece piece, BoundingBox clipped, SurfaceFold fold,
                                                  StructureTemplateManager templates, @Nullable ChunkPos foldSource, boolean grade) {
        boolean moved = foldSource != null;
        var copy = new PoolElementStructurePiece(templates, piece.getElement(), moved ? fold.apply(piece.getPosition()) : piece.getPosition(),
            piece.getGroundLevelDelta(), moved ? piece.getRotation().getRotated(fold.rotation()) : piece.getRotation(),
            moved ? fold.apply(piece.getBoundingBox()) : piece.getBoundingBox());
        copy.setGenDepth(piece.getGenDepth());
        for (JigsawJunction junction : piece.getJunctions()) {
            var original = new BlockPos(junction.getSourceX(), junction.getSourceGroundY(), junction.getSourceZ());
            var point = BoundingBox.fromCorners(original, original);
            if (fold.slice(point, !moved) == null) continue;
            var position = moved ? fold.apply(original) : original;
            copy.addJunction(new JigsawJunction(position.getX(), position.getY(), position.getZ(), junction.getDeltaY(), junction.getDestProjection()));
        }
        ((JigsawPlacementClip)copy).cubism$setClip(clipped, foldSource, grade ? fold.roadGrade(moved) : null);
        return copy;
    }
}
