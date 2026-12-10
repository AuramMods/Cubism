package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class PlanetStrongholds {
    private static final double AREA_PER_STRONGHOLD = 6.0 * 2048 * 2048 / 3;

    public interface Rings {
        void cubism$useStrongholdLayout(PlanetLayout layout);
    }

    private PlanetStrongholds() {}

    public static List<ChunkPos> positions(PlanetLayout layout, long seed) {
        var random = new Random(seed * 0x9E3779B97F4A7C15L + 0x5712);
        var faces = new ArrayList<>(List.of(Face.UP, Face.EAST, Face.DOWN, Face.WEST, Face.SOUTH, Face.NORTH));
        Collections.shuffle(faces, random);
        int size = layout.diameterChunks();
        int radius = layout.radius();
        int smallCount = Mth.clamp((int)Math.round(1 + 2.0 * (size - 24) / (128 - 24)), 1, 3);
        int count = Math.max(smallCount, (int)Math.min(128, Math.round(24.0 * radius * radius / AREA_PER_STRONGHOLD)));
        int spread = Math.max(0, Math.max(Math.min(radius / 3, radius - 75), radius - 139));
        var result = new ArrayList<ChunkPos>(count);
        for (int i = 0; i < faces.size(); i++) {
            int onFace = count / faces.size() + (i < count % faces.size() ? 1 : 0);
            int grid = (int)Math.ceil(Math.sqrt(onFace));
            for (int slot = 0; slot < onFace; slot++) {
                double cell = 2.0 * spread / grid;
                double margin = grid > 1 ? 0.2 : 0;
                int x = (int)Math.round(-spread + (slot % grid + margin + (1 - 2 * margin) * random.nextDouble()) * cell);
                int z = (int)Math.round(-spread + (slot / grid + margin + (1 - 2 * margin) * random.nextDouble()) * cell);
                result.add(new ChunkPos((layout.offsetX(faces.get(i)) + x) >> 4, z >> 4));
            }
        }
        return List.copyOf(result);
    }

    static StructureStart fit(PlanetGenerator generator, StructureStart start, int bottom, int ceiling) {
        var layout = generator.layout();
        var pieces = start.getPieces();
        var whole = StructurePiece.createBoundingBox(pieces.stream());
        Face face = layout.region(start.getChunkPos().getMiddleBlockX(), start.getChunkPos().getMiddleBlockZ());
        int y = Math.max(whole.minY(), Math.max(bottom, floor(layout, whole, face)));
        if (y <= ceiling - (whole.getYSpan() - 1)) {
            int dy = y - whole.minY();
            if (dy == 0) return start;
            for (var piece : pieces) piece.move(0, dy, 0);
            return rebuilt(start, pieces);
        }

        for (var piece : pieces) {
            if (piece.getType() == StructurePieceType.STRONGHOLD_PORTAL_ROOM) {
                return fitAroundPortal(generator, start, piece, face, bottom, ceiling);
            }
        }
        return StructureStart.INVALID_START;
    }

    private static StructureStart fitAroundPortal(PlanetGenerator generator, StructureStart start, StructurePiece portal,
                                                    Face face, int bottom, int ceiling) {
        PlanetLayout layout = generator.layout();
        BoundingBox room = portal.getBoundingBox();
        int radius = layout.radius();
        int height = Math.max(bottom, Math.max(room.minY(),
            layout.centerY() + 1 + Math.max(room.getXSpan(), room.getZSpan()) / 2));
        int dy = height - room.minY();
        if (dy > ceiling - room.maxY()) return StructureStart.INVALID_START;
        int half = Math.min(radius, height - layout.centerY() - 1);
        int center = layout.offsetX(face);
        int dx = Mth.clamp(0, center - half - room.minX(), center + half - room.maxX());
        int dz = Mth.clamp(0, -half - room.minZ(), half - room.maxZ());
        var kept = new ArrayList<StructurePiece>();
        var home = start.getChunkPos();
        // A small planet can keep the portal without cutting any individual room at the fold.
        for (var piece : start.getPieces()) {
            piece.move(dx, dy, dz);
            var box = piece.getBoundingBox();
            // 1.20.1 generates references only in the eight columns around a start on each axis.
            if (box.minY() >= bottom && box.maxY() <= ceiling && generator.contains(box, box.minY())
                    && box.minX() >= home.getMinBlockX() - 128 && box.maxX() <= home.getMaxBlockX() + 128
                    && box.minZ() >= home.getMinBlockZ() - 128 && box.maxZ() <= home.getMaxBlockZ() + 128) {
                kept.add(piece);
            }
        }
        return kept.contains(portal) ? rebuilt(start, kept) : StructureStart.INVALID_START;
    }

    private static int floor(PlanetLayout layout, BoundingBox box, Face face) {
        if (layout.region(box.minX(), box.minZ()) != face || layout.region(box.maxX(), box.maxZ()) != face) return Integer.MAX_VALUE;
        return Math.max(Math.max(layout.firstOwnedY(box.minX(), box.minZ()), layout.firstOwnedY(box.maxX(), box.minZ())),
            Math.max(layout.firstOwnedY(box.minX(), box.maxZ()), layout.firstOwnedY(box.maxX(), box.maxZ())));
    }

    private static StructureStart rebuilt(StructureStart start, List<StructurePiece> pieces) {
        return new StructureStart(start.getStructure(), start.getChunkPos(), start.getReferences(), new PiecesContainer(pieces));
    }
}
