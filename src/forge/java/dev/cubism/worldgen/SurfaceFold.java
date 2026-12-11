package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/** Unfolds the horizontal plane of a structure while leaving its local up direction upright. */
record SurfaceFold(PlanetLayout layout, Face from, Direction edge, Face to, int radius) {
    SurfaceFold(PlanetLayout layout, Face from, Direction edge) {
        this(layout, from, edge, layout.radius());
    }

    SurfaceFold(PlanetLayout layout, Face from, Direction edge, int radius) {
        this(layout, from, edge, adjacent(from, edge), radius);
    }

    private static Face adjacent(Face from, Direction edge) {
        Vec3 normal = from.rotate(Vec3.atLowerCornerOf(edge.getNormal()));
        return PlanetLayout.owner(normal.x, normal.y, normal.z);
    }

    boolean crosses(BoundingBox box) {
        int cut = cut();
        return switch (edge) {
            case EAST -> box.maxX() > cut;
            case WEST -> box.minX() < cut;
            case SOUTH -> box.maxZ() > cut;
            case NORTH -> box.minZ() < cut;
            default -> throw new IllegalArgumentException("Expected a horizontal edge");
        };
    }

    private int cut() {
        BlockPos hinge = new BlockPos(layout.offsetX(from), layout.centerY() + radius, 0).relative(edge, radius);
        int coordinate = edge.getAxis().choose(hinge.getX(), hinge.getY(), hinge.getZ());
        // Exactly one wedge owns the level row at the hinge.
        return layout.firstOwnedY(hinge.getX(), hinge.getZ()) <= hinge.getY() ? coordinate : coordinate - edge.getAxisDirection().getStep();
    }

    BoundingBox slice(BoundingBox box, boolean stays) {
        int cut = cut();
        boolean positive = edge.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        boolean xAxis = edge.getAxis() == Direction.Axis.X;
        int min = xAxis ? box.minX() : box.minZ();
        int max = xAxis ? box.maxX() : box.maxZ();
        if (stays == positive) max = Math.min(max, cut - (stays ? 0 : 1));
        else min = Math.max(min, cut + (stays ? 0 : 1));
        if (min > max) return null;
        return xAxis ? new BoundingBox(min, box.minY(), box.minZ(), max, box.maxY(), box.maxZ())
            : new BoundingBox(box.minX(), box.minY(), min, box.maxX(), box.maxY(), max);
    }

    boolean crosses(int x, int z) {
        int along = edge.getAxis().choose(x, 0, z);
        return (along - cut()) * edge.getAxisDirection().getStep() > 0;
    }

    BlockPos inset(BoundingBox box) {
        if (!crosses(box)) return BlockPos.ZERO;
        int x = edge == Direction.EAST ? box.maxX() : box.minX();
        int z = edge == Direction.SOUTH ? box.maxZ() : box.minZ();
        int along = edge.getAxis().choose(x, 0, z);
        return edge.getAxis() == Direction.Axis.X ? new BlockPos(cut() - along, 0, 0) : new BlockPos(0, 0, cut() - along);
    }

    BlockPos apply(BlockPos pos) {
        return BlockPos.containing(turn(pos.getX() - layout.offsetX(from), pos.getZ(), 2 * radius))
            .offset(layout.offsetX(to), pos.getY(), 0);
    }

    private Vec3 turn(int x, int z, int distance) {
        int along = x * edge.getStepX() + z * edge.getStepZ();
        var lateral = new Vec3(x - along * edge.getStepX(), distance - along, z - along * edge.getStepZ());
        return to.unrotate(from.rotate(lateral));
    }

    Rotation rotation() {
        Vec3 east = turn(1, 0, 0);
        return switch (Direction.getNearest(east.x, east.y, east.z)) {
            case EAST -> Rotation.NONE;
            case SOUTH -> Rotation.CLOCKWISE_90;
            case WEST -> Rotation.CLOCKWISE_180;
            case NORTH -> Rotation.COUNTERCLOCKWISE_90;
            default -> throw new IllegalStateException("Fold turned a horizontal direction vertically");
        };
    }

    SurfaceFold reverse() {
        return new SurfaceFold(layout, to, rotation().rotate(edge).getOpposite(), from, radius);
    }

    BoundingBox apply(BoundingBox box) {
        return BoundingBox.fromCorners(apply(new BlockPos(box.minX(), box.minY(), box.minZ())),
            apply(new BlockPos(box.maxX(), box.maxY(), box.maxZ())));
    }

    JigsawRoadGrade roadGrade(boolean moved) {
        int y = layout.centerY() + radius;
        Direction.Axis axis = edge.getAxis();
        if (!moved) return new JigsawRoadGrade(edge, cut(), y);
        var source = axis == Direction.Axis.X ? new BlockPos(cut(), y, 0) : new BlockPos(layout.offsetX(from), y, cut());
        var target = apply(source.relative(edge));
        var outward = rotation().rotate(edge).getOpposite();
        return new JigsawRoadGrade(outward, outward.getAxis().choose(target.getX(), y, target.getZ()), y);
    }
}
