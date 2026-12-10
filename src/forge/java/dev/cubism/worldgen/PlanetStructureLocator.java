package dev.cubism.worldgen;

import com.mojang.datafixers.util.Pair;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.cube.PlanetSurfacePaths;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.phys.Vec3;

public final class PlanetStructureLocator {
    private final PlanetGenerator generator;
    private final ServerLevel level;
    private final StructureManager structures;
    private final ChunkGeneratorStructureState generatorState;
    private final boolean skipReferenced;
    private final EnumMap<Face, SearchFace> faces = new EnumMap<>(Face.class);
    private double bestDistance = Double.POSITIVE_INFINITY;
    private Pair<BlockPos, Holder<Structure>> best;
    private StructureStart reference;

    public static @Nullable Pair<BlockPos, Holder<Structure>> find(PlanetGenerator generator, ServerLevel level,
            HolderSet<Structure> wanted, BlockPos position, int radius, boolean skipReferenced) {
        PlanetLayout layout = generator.layout();
        Vec3 origin = PlanetSurfacePaths.fromSurface(layout, Vec3.atCenterOf(position));
        Face source = layout.region(Mth.floor(origin.x), Mth.floor(origin.z));
        if (source == null) return null;
        var search = new PlanetStructureLocator(generator, level, origin, source, skipReferenced);
        return search.find(wanted, radius);
    }

    private PlanetStructureLocator(PlanetGenerator generator, ServerLevel level, Vec3 origin, Face source, boolean skipReferenced) {
        this.generator = generator;
        this.level = level;
        this.structures = level.structureManager();
        this.generatorState = level.getChunkSource().getGeneratorState();
        this.skipReferenced = skipReferenced;
        PlanetLayout layout = generator.layout();
        Vec3 cube = layout.toCube(source, new Vec3(origin.x, PlanetLayout.SURFACE_Y + 0.5, origin.z));
        int half = layout.spacing() / 2;
        for (Face face : Face.values()) {
            if (face == Face.SPACE) continue;
            int offset = layout.offsetX(face);
            Vec3 center = layout.toStorage(face, cube);
            int x = Mth.clamp(Mth.floor(center.x), offset - half, offset + half - 1);
            int z = Mth.clamp(Mth.floor(center.z), -half + 1, half - 1);
            faces.put(face, new SearchFace(x, z, PlanetSurfacePaths.unfoldedOrigins(layout, source, face, origin)));
        }
    }

    private @Nullable Pair<BlockPos, Holder<Structure>> find(HolderSet<Structure> wanted, int radius) {
        var placements = new LinkedHashMap<StructurePlacement, Set<Holder<Structure>>>();
        for (var structure : wanted) {
            for (var placement : generatorState.getPlacementsForStructure(structure)) {
                placements.computeIfAbsent(placement, ignored -> new LinkedHashSet<>()).add(structure);
            }
        }
        for (var entry : placements.entrySet()) {
            if (entry.getKey() instanceof ConcentricRingsStructurePlacement rings) {
                var chunks = generatorState.getRingPositionsFor(rings);
                if (chunks != null) for (var chunk : chunks) consider(rings, entry.getValue(), chunk);
            }
        }
        for (var entry : placements.entrySet()) {
            if (entry.getKey() instanceof RandomSpreadStructurePlacement spread) search(spread, entry.getValue(), radius);
        }
        if (reference != null) structures.addReference(reference);
        return best;
    }

    private void search(RandomSpreadStructurePlacement placement, Set<Holder<Structure>> wanted, int radius) {
        PlanetLayout layout = generator.layout();
        int extent = Math.min(layout.spacing() / 2, level.getMaxBuildHeight() - layout.centerY());
        if (extent <= 0) return;

        int spacing = placement.spacing();
        int size = SectionPos.sectionToBlockCoord(spacing);
        BlockPos offset = placement.getLocatePos(new ChunkPos(0, 0));
        for (var entry : faces.entrySet()) {
            Face face = entry.getKey();
            SearchFace search = entry.getValue();
            int originX = Math.floorDiv(search.x, size);
            int originZ = Math.floorDiv(search.z, size);
            int faceX = layout.offsetX(face);
            int minX = Math.floorDiv(faceX - extent, size);
            int maxX = Math.floorDiv(faceX + extent - 1, size);
            int minZ = Math.floorDiv(-extent, size);
            int maxZ = Math.floorDiv(extent - 1, size);
            int limit = Math.min(radius, Math.max(Math.max(originX - minX, maxX - originX),
                    Math.max(originZ - minZ, maxZ - originZ)));
            for (int ring = 0; ring <= limit; ring++) {
                if (ring > 0 && search.outsideSqr(originX, originZ, ring, size, offset) >= bestDistance) break;
                for (int x = Math.max(minX, originX - ring); x <= Math.min(maxX, originX + ring); x++) {
                    if (Math.abs(x - originX) == ring) {
                        for (int z = Math.max(minZ, originZ - ring); z <= Math.min(maxZ, originZ + ring); z++) {
                            searchCell(placement, wanted, face, x, z);
                        }
                    } else {
                        int near = originZ - ring, far = originZ + ring;
                        if (near >= minZ && near <= maxZ) searchCell(placement, wanted, face, x, near);
                        if (far >= minZ && far <= maxZ) searchCell(placement, wanted, face, x, far);
                    }
                }
            }
        }
    }

    private void searchCell(RandomSpreadStructurePlacement placement, Set<Holder<Structure>> wanted, Face face, int x, int z) {
        int spacing = placement.spacing();
        ChunkPos chunk = placement.getPotentialStructureChunk(generatorState.getLevelSeed(), x * spacing, z * spacing);
        if (generator.layout().region(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()) == face) consider(placement, wanted, chunk);
    }

    private void consider(StructurePlacement placement, Set<Holder<Structure>> wanted, ChunkPos chunk) {
        SearchFace search = faces.get(generator.layout().region(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()));
        if (search == null || generator.firstOwnedY(chunk) >= level.getMaxBuildHeight()) return;

        BlockPos position = placement.getLocatePos(chunk);
        double distance = search.distanceSqr(position);
        if (distance >= bestDistance) return;
        for (var structure : wanted) {
            var presence = structures.checkStructurePresence(chunk, structure.value(), skipReferenced);
            if (presence == StructureCheckResult.START_NOT_PRESENT) continue;
            if (!skipReferenced && presence == StructureCheckResult.START_PRESENT) {
                accept(position, structure, distance, null);
                return;
            }
            var access = level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS);
            var start = structures.getStartForStructure(SectionPos.bottomOf(access), structure.value(), access);
            if (start != null && start.isValid() && (!skipReferenced || start.canBeReferenced())) {
                accept(position, structure, distance, skipReferenced ? start : null);
                return;
            }
        }
    }

    private void accept(BlockPos position, Holder<Structure> structure, double distance, @Nullable StructureStart start) {
        best = Pair.of(position, structure);
        bestDistance = distance;
        reference = start;
    }

    private record SearchFace(int x, int z, List<Vec3> origins) {
        double distanceSqr(BlockPos target) {
            double nearest = Double.POSITIVE_INFINITY;
            for (Vec3 origin : origins) {
                nearest = Math.min(nearest, Mth.square(target.getX() + 0.5 - origin.x)
                        + Mth.square(target.getZ() + 0.5 - origin.z));
            }
            return nearest;
        }

        double outsideSqr(int cellX, int cellZ, int ring, int size, BlockPos offset) {
            // A later candidate must leave the inspected placement cells along at least one axis.
            double left = (cellX - ring + 1.0) * size + offset.getX();
            double right = (cellX + ring) * (double)size + offset.getX();
            double near = (cellZ - ring + 1.0) * size + offset.getZ();
            double far = (cellZ + ring) * (double)size + offset.getZ();
            double nearest = Double.POSITIVE_INFINITY;
            for (Vec3 origin : origins) {
                double dx = Math.min(origin.x - left, right - origin.x);
                double dz = Math.min(origin.z - near, far - origin.z);
                nearest = Math.min(nearest, Mth.square(Math.max(0, Math.min(dx, dz))));
            }
            return nearest;
        }
    }
}
