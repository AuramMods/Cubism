package dev.cubism.cube;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongConsumer;
import java.util.function.LongUnaryOperator;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record PlanetLayout(int diameterChunks) {
    public static final int SURFACE_Y = 64;
    public static final int SPACE_X = -10_000_000;
    public static final int SPACE_HALF = 8_000_000;

    public PlanetLayout {
        if (diameterChunks < 7 || diameterChunks > 62500) {
            throw new IllegalArgumentException("Planet diameter must be between 7 and 62500 chunks");
        }
    }

    public int radius() {
        return diameterChunks * 8;
    }

    public int centerY() {
        return SURFACE_Y - radius();
    }

    public int atmosphereTop() {
        return radius() + 256;
    }

    public int spacing() {
        return (atmosphereTop() / 16 + 1) * 32;
    }

    public enum Face {
        UP, EAST, DOWN, WEST, SOUTH, NORTH, SPACE;

        public Vec3 rotate(Vec3 v) {
            return switch (this) {
                case UP, SPACE -> v;
                case EAST -> new Vec3(v.y, -v.x, v.z);
                case DOWN -> new Vec3(-v.x, -v.y, v.z);
                case WEST -> new Vec3(-v.y, v.x, v.z);
                case SOUTH -> new Vec3(v.x, -v.z, v.y);
                case NORTH -> new Vec3(v.x, v.z, -v.y);
            };
        }

        public float yawFrom(Face previous, Vec3 localLook) {
            Vec3 heading = localLook.horizontalDistanceSqr() < 1.0E-6
                ? unrotate(previous.rotate(new Vec3(0, -1, 0))) : localLook;
            return (float)Math.toDegrees(Math.atan2(-heading.x, heading.z));
        }

        public Vec3 unrotate(Vec3 v) {
            return switch (this) {
                case EAST -> WEST.rotate(v);
                case WEST -> EAST.rotate(v);
                case SOUTH -> NORTH.rotate(v);
                case NORTH -> SOUTH.rotate(v);
                default -> rotate(v);
            };
        }
    }

    public int offsetX(Face face) {
        return face == Face.SPACE ? SPACE_X : face.ordinal() * spacing();
    }

    public Face region(int x, int z) {
        if (Math.abs((long)x - SPACE_X) < SPACE_HALF && Math.abs((long)z) < SPACE_HALF) {
            return Face.SPACE;
        }
        int strip = Math.floorDiv(x + spacing() / 2, spacing());
        if (strip < 0 || strip >= Face.SPACE.ordinal() || Math.abs((long)z) >= spacing() / 2) {
            return null;
        }
        return switch (strip) {
            case 0 -> Face.UP;
            case 1 -> Face.EAST;
            case 2 -> Face.DOWN;
            case 3 -> Face.WEST;
            case 4 -> Face.SOUTH;
            default -> Face.NORTH;
        };
    }

    // The center of the common block grid is the center of a block on every face.
    public Vec3 toCube(Face face, Vec3 storage) {
        return face.rotate(storage.subtract(offsetX(face) + 0.5, centerY() + 0.5, 0.5));
    }

    public Vec3 inFrame(Face observer, Vec3 target) {
        var source = region(net.minecraft.util.Mth.floor(target.x), net.minecraft.util.Mth.floor(target.z));
        if (source == null || observer == null || observer == source) return target;
        return toStorage(observer, toCube(source, target));
    }

    public Vec3 fieldPosition(Vec3 storage) {
        var face = region(net.minecraft.util.Mth.floor(storage.x), net.minecraft.util.Mth.floor(storage.z));
        // A block center maps to an integer in the cube geometry and to a half-integer in a voxel field.
        return face == null ? null : toCube(face, storage).add(0.5, 0.5, 0.5);
    }

    public Vec3 toStorage(Face face, Vec3 cube) {
        return face.unrotate(cube).add(offsetX(face) + 0.5, centerY() + 0.5, 0.5);
    }

    public double sectionDistanceSqr(Vec3 observer, AABB section) {
        Face source = region((int)Math.floor(observer.x), (int)Math.floor(observer.z));
        if (source == null) return Double.POSITIVE_INFINITY;
        Vec3 cube = toCube(source, observer);
        double nearest = Double.POSITIVE_INFINITY;
        // A coarse section can contain multiple storage strips. Measure only its part in each face.
        for (Face face : Face.values()) {
            int half = face == Face.SPACE ? SPACE_HALF : spacing() / 2;
            int offset = offsetX(face);
            double minX = Math.max(section.minX, offset - half + (face == Face.SPACE ? 1 : 0));
            double maxX = Math.min(section.maxX, offset + half);
            double minZ = Math.max(section.minZ, 1 - half);
            double maxZ = Math.min(section.maxZ, half);
            if (minX >= maxX || minZ >= maxZ) continue;
            Vec3 view = toStorage(face, cube);
            double dx = Math.max(0, Math.max(minX - view.x, view.x - maxX));
            double dy = Math.max(0, Math.max(section.minY - view.y, view.y - section.maxY));
            double dz = Math.max(0, Math.max(minZ - view.z, view.z - maxZ));
            nearest = Math.min(nearest, dx * dx + dy * dy + dz * dz);
        }
        return nearest;
    }

    public Map<AABB, Vec3> terrainViews(LevelHeightAccessor height, Vec3 observer) {
        Face source = region((int)Math.floor(observer.x), (int)Math.floor(observer.z));
        int top = height.getMaxBuildHeight() - 1;
        int reach = top - centerY();
        if (source == null || reach < 0) return Map.of();
        Vec3 cube = toCube(source, observer);
        var views = new LinkedHashMap<AABB, Vec3>();
        for (Face face : Face.values()) {
            if (face == Face.SPACE) continue;
            int offset = offsetX(face);
            int half = spacing() / 2;
            // At the outermost layer, ties can give the boundary cells to another face.
            int minX = Math.max(offset - half, offset - reach);
            int maxX = Math.min(offset + half - 1, offset + reach);
            int minZ = Math.max(1 - half, -reach);
            int maxZ = Math.min(half - 1, reach);
            if (firstOwnedY(minX, 0) > top) minX++;
            if (firstOwnedY(maxX, 0) > top) maxX--;
            if (firstOwnedY(offset, minZ) > top) minZ++;
            if (firstOwnedY(offset, maxZ) > top) maxZ--;
            if (minX > maxX || minZ > maxZ) continue;
            var bounds = new AABB(minX, Math.max(height.getMinBuildHeight(), centerY()), minZ,
                maxX + 1, top + 1, maxZ + 1);
            views.put(bounds, toStorage(face, cube));
        }
        return views;
    }

    public static Face owner(double x, double y, double z) {
        double ax = Math.abs(x);
        double ay = Math.abs(y);
        double az = Math.abs(z);
        if (ay >= ax && ay >= az) return y >= 0 ? Face.UP : Face.DOWN;
        if (ax >= az) return x >= 0 ? Face.EAST : Face.WEST;
        return z >= 0 ? Face.SOUTH : Face.NORTH;
    }

    public BlockPos ownerStorage(Face face, BlockPos pos) {
        Vec3 cube = toCube(face, Vec3.atCenterOf(pos));
        return BlockPos.containing(toStorage(owner(cube.x, cube.y, cube.z), cube));
    }

    /** LOD-0 padding around the cut. Interior sections use Voxy's ordinary palette and mip builder. */
    public LongUnaryOperator seamSection(long section) {
        int x = SectionPos.x(section) << 4, y = SectionPos.y(section) << 4, z = SectionPos.z(section) << 4;
        Face face = region(x + 8, z + 8);
        if (face == null || face == Face.SPACE) return null;
        int dx = x - offsetX(face);
        int near = Math.max(Math.max(0, Math.max(dx, -dx - 15)), Math.max(0, Math.max(z, -z - 15)));
        int far = Math.max(Math.max(Math.abs(dx), Math.abs(dx + 15)), Math.max(Math.abs(z), Math.abs(z + 15)));
        if (y > centerY() + far + 1 || y + 15 < centerY() + near - 16) return null;
        return this::ownerNode;
    }

    /** Sections in other strips whose mip padding can contain canonical cells from this section. */
    public void paddedSections(long source, LongConsumer accept) {
        int x = SectionPos.x(source) << 4, y = SectionPos.y(source) << 4, z = SectionPos.z(source) << 4;
        Face face = region(x + 8, z + 8);
        if (face == null || face == Face.SPACE) return;
        int dx = x - offsetX(face);
        int far = Math.max(Math.max(Math.abs(dx), Math.abs(dx + 15)), Math.max(Math.abs(z), Math.abs(z + 15)));
        int near = Math.max(Math.max(0, Math.max(dx, -dx - 15)), Math.max(0, Math.max(z, -z - 15)));
        if (y + 15 < centerY() + near || y > centerY() + far + 48) return;
        var a = toCube(face, new Vec3(x + 0.5, y + 0.5, z + 0.5));
        var b = toCube(face, new Vec3(x + 15.5, y + 15.5, z + 15.5));
        for (Face target : Face.values()) {
            if (target == face || target == Face.SPACE) continue;
            // Face rotations only permute and negate coordinates. Opposite corners bound the whole section.
            var first = SectionPos.of(BlockPos.containing(toStorage(target, a)));
            var last = SectionPos.of(BlockPos.containing(toStorage(target, b)));
            for (int sx = Math.min(first.x(), last.x()); sx <= Math.max(first.x(), last.x()); sx++) {
                for (int sz = Math.min(first.z(), last.z()); sz <= Math.max(first.z(), last.z()); sz++) {
                    if (region(sx * 16 + 8, sz * 16 + 8) != target) continue;
                    for (int sy = Math.min(first.y(), last.y()); sy <= Math.max(first.y(), last.y()); sy++) {
                        long key = SectionPos.asLong(sx, sy, sz);
                        if (seamSection(key) != null) accept.accept(key);
                    }
                }
            }
        }
    }

    public void paddedColumns(BlockPos pos, LongConsumer dirty) {
        Face face = region(pos.getX(), pos.getZ());
        if (face == null || face == Face.SPACE) return;
        // Outside the 16-block mip halo plus a section's diagonal no other face samples this edit.
        if (pos.getY() - firstOwnedY(pos.getX(), pos.getZ()) > 48) return;
        Vec3 cube = toCube(face, Vec3.atCenterOf(pos));
        if (owner(cube.x, cube.y, cube.z) != face) return;
        for (Face neighbor : Face.values()) {
            if (neighbor == face || neighbor == Face.SPACE) continue;
            var target = BlockPos.containing(toStorage(neighbor, cube));
            if (region(target.getX(), target.getZ()) == neighbor && seamSection(SectionPos.asLong(target)) != null) {
                dirty.accept(ChunkPos.asLong(target.getX() >> 4, target.getZ() >> 4));
            }
        }
    }

    public long ownerNode(long node) {
        int x = BlockPos.getX(node);
        int y = BlockPos.getY(node);
        int z = BlockPos.getZ(node);
        Face face = region(x, z);
        if (face == null || face == Face.SPACE) return node;
        int up = y - centerY();
        if (up > Math.abs(x - offsetX(face)) && up > Math.abs(z)) return node;
        return ownerStorage(face, BlockPos.of(node)).asLong();
    }

    public int firstOwnedY(int x, int z) {
        Face face = region(x, z);
        if (face == null || face == Face.SPACE) return Integer.MAX_VALUE;
        int across = Math.max(Math.abs(x - offsetX(face)), Math.abs(z));
        int floor = centerY() + across;
        Vec3 edge = face.rotate(new Vec3(x - offsetX(face), across, z));
        return owner(edge.x, edge.y, edge.z) == face ? floor : floor + 1;
    }
}
