package dev.cubism.cube;

import dev.cubism.cube.PlanetLayout.Face;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class PlanetSurfacePaths {
    private PlanetSurfacePaths() {}

    public static Vec3 aim(PlanetLayout layout, Vec3 from, Vec3 target) {
        Face source = layout.region(Mth.floor(from.x), Mth.floor(from.z));
        Face destination = layout.region(Mth.floor(target.x), Mth.floor(target.z));
        if (source == destination || source == null || destination == null || source == Face.SPACE || destination == Face.SPACE) return target;

        int radius = layout.radius();
        Vec3 up = source.rotate(new Vec3(0, 1, 0));
        Vec3 other = destination.rotate(new Vec3(0, 1, 0));
        Vec3 viewer = onPlane(layout.toCube(source, from), up, radius);
        Vec3 point = onPlane(layout.toCube(destination, target), other, radius);
        Vec3 unfolded;
        if (up.dot(other) == 0) {
            unfolded = unfold(up, other, point, radius);
        } else {
            // Opposite faces have four possible routes. Choose the shortest on the unfolded surface.
            unfolded = null;
            double shortest = Double.POSITIVE_INFINITY;
            for (Face side : Face.values()) {
                if (side == Face.SPACE || side == source || side == destination) continue;
                Vec3 normal = side.rotate(new Vec3(0, 1, 0));
                Vec3 candidate = unfold(up, normal, unfold(normal, other, point, radius), radius);
                double distance = candidate.distanceToSqr(viewer);
                if (distance < shortest) {
                    shortest = distance;
                    unfolded = candidate;
                }
            }
        }
        Vec3 direction = source.unrotate(unfolded.subtract(viewer));
        return new Vec3(from.x + direction.x, target.y, from.z + direction.z);
    }

    private static Vec3 onPlane(Vec3 point, Vec3 normal, int radius) {
        return point.add(normal.scale(radius - point.dot(normal)));
    }

    private static Vec3 unfold(Vec3 source, Vec3 destination, Vec3 point, int radius) {
        double displacement = radius - point.dot(source);
        return point.add(source.add(destination).scale(displacement));
    }
}
