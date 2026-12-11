package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import java.util.EnumMap;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class JigsawTerrain {
    public interface Projected {
        boolean cubism$projectsToTerrain();
    }

    private static final ThreadLocal<JigsawTerrain> ACTIVE = new ThreadLocal<>();
    private static final int FLAT_TEMPLATE_HEIGHT = 3;
    private final PlanetGenerator planet;
    private final ChunkGenerator generator;
    private final LevelHeightAccessor heights;
    private final RandomState random;
    private final Face face;
    private final ChunkPos origin;
    private final EnumMap<Direction, SurfaceFold> folds = new EnumMap<>(Direction.class);
    @Nullable private Direction destinationEdge;
    private boolean rootSeated;

    @Nullable
    public static JigsawTerrain forStart(ChunkGenerator generator, LevelHeightAccessor heights, RandomState random, ChunkPos origin) {
        if (!(generator instanceof PlanetGenerator planet) || !planet.foldJigsaws()) return null;
        PlanetLayout layout = planet.layout();
        Face face = layout.region(origin.getMiddleBlockX(), origin.getMiddleBlockZ());
        if (face == null || face == Face.SPACE || !PlanetJigsawFolds.startsOnFace(layout, face, origin)) return null;
        return new JigsawTerrain(planet, generator, heights, random, face, origin);
    }

    private JigsawTerrain(PlanetGenerator planet, ChunkGenerator generator, LevelHeightAccessor heights, RandomState random,
                          Face face, ChunkPos origin) {
        this.planet = planet;
        this.generator = generator;
        this.heights = heights;
        this.random = random;
        this.face = face;
        this.origin = origin;
    }

    @Nullable
    public static JigsawTerrain active() {
        return ACTIVE.get();
    }

    public boolean samples(ChunkGenerator generator) {
        return this.generator == generator;
    }

    public boolean samplesRootOffset(ChunkGenerator generator) {
        return samples(generator) && !rootSeated;
    }

    public <T> T plan(Supplier<T> placement) {
        JigsawTerrain previous = ACTIVE.get();
        ACTIVE.set(this);
        try {
            return placement.get();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    SurfaceFold fold(Direction edge) {
        return folds.computeIfAbsent(edge, this::findHinge);
    }

    private SurfaceFold findHinge(Direction edge) {
        PlanetLayout layout = planet.layout();
        int radius = layout.radius();
        int inner = radius - planet.terrainRounding();
        if (inner == radius) return new SurfaceFold(layout, face, edge);
        int offset = layout.offsetX(face);
        boolean acrossX = edge.getAxis() == Direction.Axis.X;
        int lateral = acrossX ? origin.getMiddleBlockZ() : origin.getMiddleBlockX() - offset;
        lateral = Mth.clamp(lateral, -inner, inner);
        var line = new BlockPos(offset + (acrossX ? 0 : lateral), layout.centerY(), acrossX ? lateral : 0);
        // Each side must have ground at the first row it owns at this hinge.
        for (int r = radius; r >= inner; r--) {
            var fold = new SurfaceFold(layout, face, edge, r);
            var seam = line.relative(edge, r).above(r);
            var source = fold.crosses(seam.getX(), seam.getZ()) ? seam.relative(edge.getOpposite()) : seam;
            var target = fold.apply(source.relative(edge));
            if (hasGround(source) && hasGround(target)) return fold;
        }
        return new SurfaceFold(layout, face, edge, inner);
    }

    private boolean hasGround(BlockPos column) {
        int height = generator.getBaseHeight(column.getX(), column.getZ(), Heightmap.Types.WORLD_SURFACE_WG, heights, random);
        return height > heights.getMinBuildHeight() && height > planet.layout().firstOwnedY(column.getX(), column.getZ());
    }

    public int surfaceHeight(int x, int z, Heightmap.Types type) {
        PlanetLayout layout = planet.layout();
        int dx = x - layout.offsetX(face);
        int inner = layout.radius() - planet.terrainRounding();
        if (Math.max(Math.abs(dx), Math.abs(z)) >= inner) {
            Direction edge = Math.abs(dx) >= Math.abs(z) ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                : (z >= 0 ? Direction.SOUTH : Direction.NORTH);
            SurfaceFold fold = fold(edge);
            if (fold.crosses(x, z)) {
                var mapped = fold.apply(new BlockPos(x, 0, z));
                x = mapped.getX();
                z = mapped.getZ();
            }
        }
        return generator.getBaseHeight(x, z, type, heights, random);
    }

    public BlockPos seatRoot(BoundingBox box) {
        if (rootSeated) return BlockPos.ZERO;
        rootSeated = true;
        BoundingBox moved = box;
        for (Direction edge : Direction.Plane.HORIZONTAL) {
            BlockPos shift = fold(edge).inset(moved);
            if (!shift.equals(BlockPos.ZERO)) moved = moved.moved(shift.getX(), 0, shift.getZ());
        }
        return new BlockPos(moved.minX() - box.minX(), 0, moved.minZ() - box.minZ());
    }

    public boolean acceptChild(VoxelShape child, int templateHeight) {
        // Both collision tests inset the proposed inclusive block box by a quarter block.
        var candidate = child.bounds();
        var box = new BoundingBox(Mth.floor(candidate.minX), Mth.floor(candidate.minY), Mth.floor(candidate.minZ),
            Mth.floor(candidate.maxX), Mth.floor(candidate.maxY), Mth.floor(candidate.maxZ));
        SurfaceFold crossing = null;
        for (Direction edge : Direction.Plane.HORIZONTAL) {
            SurfaceFold fold = fold(edge);
            if (!fold.crosses(box)) continue;
            if (crossing != null || destinationEdge != null && destinationEdge != edge) return false;
            crossing = fold;
        }
        if (crossing == null) return planet.contains(box, box.minY());
        BoundingBox source = crossing.slice(box, true);
        BoundingBox target = crossing.slice(box, false);
        if (source != null && (templateHeight > FLAT_TEMPLATE_HEIGHT || !planet.contains(source, source.minY()))) return false;
        if (!planet.contains(crossing.apply(target), target.minY())) return false;
        destinationEdge = crossing.edge();
        return true;
    }
}
