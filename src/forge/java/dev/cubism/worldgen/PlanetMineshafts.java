package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

final class PlanetMineshafts {
    private record Slice(StructurePiece piece, BoundingBox bounds, boolean moved, boolean split) {}
    private record Fold(SurfaceFold turn, ChunkPos host, List<Slice> slices) {}

    static boolean hasSavedPlacement(StructureStart start) {
        return start.isValid() && start.getStructure().type() == StructureType.MINESHAFT
            && start.getPieces().get(0) instanceof StructurePlacementClip placement && placement.cubism$clip() != null;
    }

    static void createStarts(NoisePlanetGenerator planet, RegistryAccess registries, ChunkGeneratorStructureState state,
                             StructureManager structures, ChunkAccess chunk, StructureTemplateManager templates,
                             PlanetJigsawFolds.Generation vanilla) {
        var type = registries.registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.MINESHAFT);
        if (type == null || type.getClass() != MineshaftStructure.class) return;
        var placements = state.possibleStructureSets().stream().map(holder -> holder.value())
            .filter(set -> set.structures().stream().anyMatch(entry -> entry.structure().value() == type))
            .map(set -> set.placement()).toList();
        if (placements.isEmpty()) return;
        ChunkPos host = chunk.getPos();
        PlanetLayout layout = planet.layout();
        Face face = layout.region(host.getMiddleBlockX(), host.getMiddleBlockZ());
        if (face == null || face == Face.SPACE) return;
        StructureStart local = chunk.getStartForStructure(type);
        if (local != null && hasSavedPlacement(local)) return;
        var heights = chunk.getHeightAccessorForGeneration();
        int floor = planet.decorationFloor(heights);
        int ceiling = Math.min(planet.getSeaLevel() - 10, heights.getMaxBuildHeight() - 1);
        var context = new StructurePieceSerializationContext(null, registries, templates);
        var pieces = new ArrayList<StructurePiece>();
        if (local != null && local.isValid()) {
            Fold fold = plan(planet, local, face, floor, ceiling);
            if (fold != null) {
                for (Slice slice : fold.slices()) if (!slice.moved()) pieces.add(copy(slice, fold.turn(), context));
            }
        }

        var middle = new BlockPos(host.getMiddleBlockX(), 0, host.getMiddleBlockZ());
        int minRadius = Math.max(1, floor - layout.centerY() - 1);
        int maxRadius = Math.min(layout.radius(), ceiling - layout.centerY());
        // The receiver's anchor is the rotated source chunk center. Its inverse sweeps one line across
        // possible hinge heights, so it can find starts without reading or scheduling the other strip.
        for (Direction edge : Direction.Plane.HORIZONTAL) {
            if (minRadius > maxRadius) break;
            var shallow = new SurfaceFold(layout, face, edge, maxRadius);
            var deep = new SurfaceFold(layout, face, edge, minRadius);
            var from = shallow.apply(middle);
            var to = deep.apply(middle);
            Direction sourceEdge = shallow.reverse().edge();
            int dx = Math.abs(sourceEdge.getStepX()) * 8;
            int dz = Math.abs(sourceEdge.getStepZ()) * 8;
            for (int x = (Math.min(from.getX(), to.getX()) - dx) >> 4; x <= (Math.max(from.getX(), to.getX()) + dx) >> 4; x++) {
                for (int z = (Math.min(from.getZ(), to.getZ()) - dz) >> 4; z <= (Math.max(from.getZ(), to.getZ()) + dz) >> 4; z++) {
                    var origin = new ChunkPos(x, z);
                    if (!PlanetJigsawFolds.startsOnFace(layout, shallow.to(), origin)
                        || placements.stream().noneMatch(placement -> placement.isStructureChunk(state, origin.x, origin.z))) continue;
                    var scratch = new ProtoChunk(origin, UpgradeData.EMPTY, heights, registries.registryOrThrow(Registries.BIOME), null);
                    vanilla.create(registries, state, structures, scratch, templates);
                    var remote = scratch.getStartForStructure(type);
                    if (remote == null || !remote.isValid()) continue;
                    Fold fold = plan(planet, remote, shallow.to(), floor, ceiling);
                    if (fold == null || fold.turn() == null || !fold.host().equals(host)) continue;
                    for (Slice slice : fold.slices()) if (slice.moved()) pieces.add(copy(slice, fold.turn(), context));
                }
            }
        }
        if (!pieces.isEmpty()) {
            chunk.setStartForStructure(type, new StructureStart(type, host, local == null ? 0 : local.getReferences(), new PiecesContainer(pieces)));
        } else if (local != null && local.isValid()) {
            chunk.setStartForStructure(type, StructureStart.INVALID_START);
        }
    }

    @Nullable
    private static Fold plan(NoisePlanetGenerator planet, StructureStart start, Face face, int floor, int ceiling) {
        var pieces = start.getPieces();
        if (pieces.get(0).getType() != StructurePieceType.MINE_SHAFT_ROOM) return null;
        var root = pieces.get(0).getBoundingBox();
        var layout = planet.layout();
        var origin = start.getChunkPos();
        if (!PlanetJigsawFolds.startsOnFace(layout, face, origin)) return null;
        int rootFloor = Math.max(Math.max(layout.firstOwnedY(root.minX(), root.minZ()), layout.firstOwnedY(root.maxX(), root.minZ())),
            Math.max(layout.firstOwnedY(root.minX(), root.maxZ()), layout.firstOwnedY(root.maxX(), root.maxZ())));
        var bounds = start.getBoundingBox();
        int lift = Math.max(0, Math.max(rootFloor - root.minY(), floor - bounds.minY()));
        if (lift > 0 && bounds.maxY() + lift > ceiling) return null;
        if (lift > 0) pieces.forEach(piece -> piece.move(0, lift, 0));
        if (!fits(planet, pieces.get(0).getBoundingBox(), origin)) return null;

        for (StructurePiece piece : pieces) {
            if (piece.getType() != StructurePieceType.MINE_SHAFT_CORRIDOR) continue;
            var box = piece.getBoundingBox();
            int radius = box.minY() - 1 - layout.centerY();
            if (radius < 1 || radius > layout.radius()) continue;
            for (Direction edge : Direction.Plane.HORIZONTAL) {
                if (piece.getOrientation().getAxis() != edge.getAxis()) continue;
                var turn = new SurfaceFold(layout, face, edge, radius);
                if (turn.slice(box, true) == null || turn.slice(box, false) == null) continue;
                var host = new ChunkPos(turn.apply(new BlockPos(origin.getMiddleBlockX(), 0, origin.getMiddleBlockZ())));
                if (layout.region(host.getMiddleBlockX(), host.getMiddleBlockZ()) != turn.to()) continue;
                var slices = connected(slices(planet, pieces, origin, turn, host));
                if (slices.stream().anyMatch(Slice::moved)) return new Fold(turn, host, slices);
            }
        }

        return new Fold(null, origin, connected(pieces.stream().filter(piece -> fits(planet, piece.getBoundingBox(), origin))
            .map(piece -> new Slice(piece, piece.getBoundingBox(), false, false)).toList()));
    }

    private static List<Slice> slices(NoisePlanetGenerator planet, List<StructurePiece> pieces, ChunkPos origin,
                                      SurfaceFold turn, ChunkPos host) {
        var result = new ArrayList<Slice>();
        for (StructurePiece piece : pieces) {
            var box = piece.getBoundingBox();
            var other = turn.apply(box);
            boolean home = fits(planet, box, origin);
            boolean away = fits(planet, other, host);
            boolean prefersAway = piece != pieces.get(0) && turn.crosses(box.getCenter().getX(), box.getCenter().getZ());
            if (home && (!away || !prefersAway)) {
                result.add(new Slice(piece, box, false, false));
            } else if (away) {
                result.add(new Slice(piece, other, true, false));
            } else if (piece.getType() == StructurePieceType.MINE_SHAFT_CORRIDOR
                && piece.getOrientation().getAxis() == turn.edge().getAxis()
                && turn.slice(box, true) != null && turn.slice(box, false) != null) {
                // Both halves keep the raw corridor dimensions for vanilla posts and rails. The wedge clips
                // individual writes. The top occupied row bounds the columns that may need references.
                var kept = wedgeColumns(turn.layout(), turn.from(), box);
                var moved = wedgeColumns(turn.layout(), turn.to(), other);
                if (kept != null && moved != null && inReferenceRange(kept, origin) && inReferenceRange(moved, host)) {
                    result.add(new Slice(piece, kept, false, true));
                    result.add(new Slice(piece, moved, true, true));
                }
            }
        }
        return result;
    }

    @Nullable
    private static BoundingBox wedgeColumns(PlanetLayout layout, Face face, BoundingBox box) {
        int radius = box.maxY() - layout.centerY();
        for (Direction edge : Direction.Plane.HORIZONTAL) {
            box = new SurfaceFold(layout, face, edge, radius).slice(box, true);
            if (box == null) return null;
        }
        return box;
    }

    private static List<Slice> connected(List<Slice> slices) {
        var kept = new ArrayList<Slice>();
        var visited = new boolean[slices.size()];
        kept.add(slices.get(0));
        visited[0] = true;
        for (int at = 0; at < kept.size(); at++) {
            var current = kept.get(at);
            for (int i = 1; i < slices.size(); i++) {
                var test = slices.get(i);
                if (!visited[i] && touches(current, test)) {
                    visited[i] = true;
                    kept.add(test);
                }
            }
        }
        var ordered = new ArrayList<Slice>(kept.size());
        for (int i = 0; i < slices.size(); i++) {
            if (visited[i]) ordered.add(slices.get(i));
        }
        return ordered;
    }

    private static boolean touches(Slice left, Slice right) {
        if (left.moved() != right.moved()) return left.piece() == right.piece();
        var a = left.bounds();
        var b = right.bounds();
        return gap(a.minX(), a.maxX(), b.minX(), b.maxX()) + gap(a.minY(), a.maxY(), b.minY(), b.maxY())
            + gap(a.minZ(), a.maxZ(), b.minZ(), b.maxZ()) <= 1;
    }

    private static int gap(int amin, int amax, int bmin, int bmax) {
        return Math.max(0, Math.max(bmin - amax, amin - bmax));
    }

    private static boolean fits(NoisePlanetGenerator planet, BoundingBox box, ChunkPos host) {
        return inReferenceRange(box, host) && planet.contains(box, box.minY())
            && planet.canDecorate(new BlockPos(box.minX(), box.minY(), box.minZ()));
    }

    private static boolean inReferenceRange(BoundingBox box, ChunkPos host) {
        return (box.minX() >> 4) >= host.x - 8 && (box.maxX() >> 4) <= host.x + 8
            && (box.minZ() >> 4) >= host.z - 8 && (box.maxZ() >> 4) <= host.z + 8;
    }

    private static StructurePiece copy(Slice slice, @Nullable SurfaceFold turn, StructurePieceSerializationContext context) {
        StructurePiece piece = slice.piece();
        var tag = piece.createTag(context);
        if (slice.moved()) {
            var rotation = turn.rotation();
            BoundingBox.CODEC.encodeStart(NbtOps.INSTANCE, turn.apply(piece.getBoundingBox())).result().ifPresent(box -> tag.put("BB", box));
            if (piece.getOrientation() != null) tag.putInt("O", rotation.rotate(piece.getOrientation()).get2DDataValue());
            if (tag.contains("D")) tag.putInt("D", rotation.rotate(Direction.from2DDataValue(tag.getInt("D"))).get2DDataValue());
            // A clipped duplicate must not produce a second cave-spider spawner for the same corridor.
            if (slice.split() && tag.getBoolean("sc")) tag.putBoolean("hps", true);
        }
        BoundingBox.CODEC.encodeStart(NbtOps.INSTANCE, slice.bounds()).result().ifPresent(box -> tag.put("CubismMineClip", box));
        return piece.getType().load(context, tag);
    }
}
