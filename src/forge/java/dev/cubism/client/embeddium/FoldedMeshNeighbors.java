package dev.cubism.client.embeddium;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.seam.SeamStates;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.function.LongConsumer;
import javax.annotation.Nullable;
import me.jellysquid.mods.sodium.client.world.cloned.ChunkRenderContext;
import me.jellysquid.mods.sodium.client.world.cloned.ClonedChunkSection;
import me.jellysquid.mods.sodium.client.world.cloned.ClonedChunkSectionCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public final class FoldedMeshNeighbors {
    private static final int PADDING = 2;
    private static final Direction[] FLUID_NEIGHBORS = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};

    public interface Context {
        @Nullable PlanetLayout cubism$layout();
        FoldedMeshNeighbors cubism$neighbors();
        void cubism$setPlanet(@Nullable PlanetLayout layout, @Nullable FoldedMeshNeighbors neighbors);
    }

    public interface Slice {
        BlockState cubism$geometryState(int x, int y, int z);
        void cubism$clearShadeBlock();
    }

    private final PlanetLayout layout;
    private final Face face;
    private final BoundingBox volume;
    private final Long2ObjectOpenHashMap<ClonedChunkSection> sections = new Long2ObjectOpenHashMap<>();

    private FoldedMeshNeighbors(PlanetLayout layout, Face face, BoundingBox volume) {
        this.layout = layout;
        this.face = face;
        this.volume = volume;
    }

    public static @Nullable FoldedMeshNeighbors capture(Level level, @Nullable PlanetLayout layout, ChunkRenderContext context,
                                                        ClonedChunkSectionCache cache) {
        if (layout == null) return null;
        var center = context.getOrigin().center();
        var face = layout.region(center.getX(), center.getZ());
        var volume = context.getVolume();
        if (face == null || face == Face.SPACE || insideWedge(layout, face, volume)) return null;

        var result = new FoldedMeshNeighbors(layout, face, volume);
        // Use the same cloned cache as the storage neighbors. Mesh workers must not read live chunks or light.
        projectedSections(level, layout, face, volume, 0, 1, key -> {
            int x = SectionPos.x(key), z = SectionPos.z(key);
            if (level.getChunkSource().getChunkNow(x, z) != null) {
                result.sections.put(key, cache.acquire(x, SectionPos.y(key), z));
            }
        });
        return result;
    }

    public @Nullable BlockPos owner(int x, int y, int z) {
        if (!contains(x, y, z)) return null;
        if (y - layout.centerY() > Math.max(Math.abs(x - layout.offsetX(face)), Math.abs(z))
            && layout.region(x, z) == face) return null;
        var pos = new BlockPos(x, y, z);
        var owner = layout.ownerStorage(face, pos);
        return owner.equals(pos) && layout.region(x, z) == face ? null : owner;
    }

    public BlockState block(BlockGetter local, BlockPos owner, int x, int y, int z) {
        var section = sections.get(SectionPos.asLong(owner));
        if (section == null) return Blocks.AIR.defaultBlockState();
        var state = copiedBlock(section, owner);
        if (state.isAir() && y - 1 < layout.firstOwnedY(x, z)) {
            // The owning face draws the water surface under this alias. Keep the rim only at the exposed layer.
            var below = owner.below();
            var fluid = below.getY() >= layout.firstOwnedY(below.getX(), below.getZ())
                ? copiedBlock(sections.get(SectionPos.asLong(below)), below).getFluidState()
                : fluidBeside(local, x, y, z);
            if (!fluid.isEmpty()) return fluid.createLegacyBlock();
        }
        var turned = SeamStates.turn(state, layout.region(owner.getX(), owner.getZ()), face);
        return turned.isAir() && !state.getFluidState().isEmpty() ? state : turned;
    }

    private FluidState fluidBeside(BlockGetter local, int x, int y, int z) {
        for (var direction : FLUID_NEIGHBORS) {
            int nx = x + direction.getStepX(), nz = z + direction.getStepZ();
            if (!contains(nx, y, nz) || y >= volume.maxY() || layout.region(nx, nz) != face
                || y < layout.firstOwnedY(nx, nz)) continue;
            var pos = new BlockPos(nx, y, nz);
            var fluid = local.getFluidState(pos);
            if (!fluid.isEmpty() && !local.getFluidState(pos.above()).isEmpty()) return fluid;
        }
        return Fluids.EMPTY.defaultFluidState();
    }

    private boolean contains(int x, int y, int z) {
        return x >= volume.minX() && x <= volume.maxX() && y >= volume.minY() && y <= volume.maxY()
            && z >= volume.minZ() && z <= volume.maxZ();
    }

    private static BlockState copiedBlock(@Nullable ClonedChunkSection section, BlockPos pos) {
        var palette = section == null ? null : section.getBlockData();
        if (palette == null) return Blocks.AIR.defaultBlockState();
        return palette.get(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }

    public int light(BlockPos owner, LightLayer layer) {
        var section = sections.get(SectionPos.asLong(owner));
        var data = section == null ? null : section.getLightArray(layer);
        return data == null ? 0 : data.get(owner.getX() & 15, owner.getY() & 15, owner.getZ() & 15);
    }

    public static void dependentSections(Level level, PlanetLayout layout, int x, int y, int z, LongConsumer dirty) {
        var face = layout.region((x << 4) + 8, (z << 4) + 8);
        if (face == null || face == Face.SPACE) return;
        int bx = x << 4, by = y << 4, bz = z << 4;
        var padded = new BoundingBox(bx - PADDING, by - PADDING, bz - PADDING,
            bx + 15 + PADDING, by + 15 + PADDING, bz + 15 + PADDING);
        if (insideWedge(layout, face, padded)) return;
        // A fluid edit can also change how the other face reads an air owner one block above it.
        projectedSections(level, layout, face, new BoundingBox(bx, by, bz, bx + 15, by + 16, bz + 15), PADDING, 0, dirty);
    }

    private static boolean insideWedge(PlanetLayout layout, Face face, BoundingBox box) {
        int offset = layout.offsetX(face), half = layout.spacing() / 2;
        int far = Math.max(Math.max(Math.abs(box.minX() - offset), Math.abs(box.maxX() - offset)),
            Math.max(Math.abs(box.minZ()), Math.abs(box.maxZ())));
        return far < half && box.minY() - layout.centerY() > far;
    }

    private static void projectedSections(Level level, PlanetLayout layout, Face source, BoundingBox box, int pad,
                                          int below, LongConsumer accept) {
        var a = layout.toCube(source, new Vec3(box.minX() + .5, box.minY() + .5, box.minZ() + .5));
        var b = layout.toCube(source, new Vec3(box.maxX() + .5, box.maxY() + .5, box.maxZ() + .5));
        for (var face : Face.values()) {
            if (face == source || face == Face.SPACE) continue;
            // Face rotations permute axes, so the two projected corners still bound the complete box.
            var p = BlockPos.containing(layout.toStorage(face, a));
            var q = BlockPos.containing(layout.toStorage(face, b));
            int minY = Math.max(level.getMinBuildHeight(), Math.min(p.getY(), q.getY()) - pad - below);
            int maxY = Math.min(level.getMaxBuildHeight() - 1, Math.max(p.getY(), q.getY()) + pad);
            if (minY > maxY) continue;
            for (int x = (Math.min(p.getX(), q.getX()) - pad) >> 4; x <= (Math.max(p.getX(), q.getX()) + pad) >> 4; x++) {
                for (int z = (Math.min(p.getZ(), q.getZ()) - pad) >> 4; z <= (Math.max(p.getZ(), q.getZ()) + pad) >> 4; z++) {
                    if (layout.region((x << 4) + 8, (z << 4) + 8) != face) continue;
                    for (int y = minY >> 4; y <= maxY >> 4; y++) accept.accept(SectionPos.asLong(x, y, z));
                }
            }
        }
    }
}
