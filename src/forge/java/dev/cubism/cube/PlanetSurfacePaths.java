package dev.cubism.cube;

import dev.cubism.cube.PlanetLayout.Face;
import java.util.ArrayList;
import java.util.List;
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
        return project(from, target, source, viewer, route(source, destination, viewer, point, radius), point);
    }

    public static Vec3 fromSurface(PlanetLayout layout, Vec3 position) {
        if (layout.region(Mth.floor(position.x), Mth.floor(position.z)) != Face.SPACE) return position;
        Vec3 cube = layout.toCube(Face.SPACE, position);
        Face face = PlanetLayout.owner(cube.x, cube.y, cube.z);
        double height = face.unrotate(cube).y;
        return layout.toStorage(face, height > 0 ? cube.scale(layout.radius() / height) : new Vec3(0, layout.radius(), 0));
    }

    public static double distanceSqr(PlanetLayout layout, Vec3 from, Vec3 target) {
        Vec3 source = fromSurface(layout, from);
        return aim(layout, source, target).subtract(source).horizontalDistanceSqr();
    }

    public static List<Vec3> unfoldedOrigins(PlanetLayout layout, Face source, Face destination, Vec3 position) {
        int radius = layout.radius();
        Vec3 up = source.rotate(new Vec3(0, 1, 0));
        Vec3 other = destination.rotate(new Vec3(0, 1, 0));
        Vec3 point = onPlane(layout.toCube(source, position), up, radius);
        if (source == destination) return List.of(position);
        if (up.dot(other) == 0) return List.of(layout.toStorage(destination, unfold(other, up, point, radius)));
        // Each route unfolds isometrically, so the origin can be unfolded into the destination once.
        var origins = new ArrayList<Vec3>(4);
        for (Face side : Face.values()) {
            if (side == source || side == destination || side == Face.SPACE) continue;
            Vec3 middle = side.rotate(new Vec3(0, 1, 0));
            origins.add(layout.toStorage(destination, unfold(other, middle, unfold(middle, up, point, radius), radius)));
        }
        return origins;
    }

    private record Route(Vec3 source, Vec3 middle, Vec3 destination, int radius) {
        Vec3 project(Vec3 point) {
            if (middle == null) return unfold(source, destination, point, radius);
            return unfold(source, middle, unfold(middle, destination, point, radius), radius);
        }
    }

    private static Route route(Face source, Face destination, Vec3 viewer, Vec3 point, int radius) {
        Vec3 up = source.rotate(new Vec3(0, 1, 0));
        Vec3 other = destination.rotate(new Vec3(0, 1, 0));
        if (up.dot(other) == 0) {
            return new Route(up, null, other, radius);
        }
        // Opposite faces have four possible routes. Choose the shortest on the unfolded surface.
        Route best = null;
        double shortest = Double.POSITIVE_INFINITY;
        for (Face side : Face.values()) {
            if (side == Face.SPACE || side == source || side == destination) continue;
            var candidate = new Route(up, side.rotate(new Vec3(0, 1, 0)), other, radius);
            double distance = candidate.project(point).distanceToSqr(viewer);
            if (distance < shortest) {
                shortest = distance;
                best = candidate;
            }
        }
        return best;
    }

    private static Vec3 project(Vec3 from, Vec3 target, Face source, Vec3 viewer, Route route, Vec3 point) {
        Vec3 direction = source.unrotate(route.project(point).subtract(viewer));
        return new Vec3(from.x + direction.x, target.y, from.z + direction.z);
    }

    public record MapMarker(Vec3 position, double yaw) {}

    public static MapMarker playerMarker(PlanetLayout layout, Vec3 center, Vec3 position, double halfHeight, Vec3 look, double yaw) {
        Face source = layout.region(Mth.floor(center.x), Mth.floor(center.z));
        Face stored = layout.region(Mth.floor(position.x), Mth.floor(position.z));
        if (source == null || stored == null || source == Face.SPACE || stored == Face.SPACE) {
            return new MapMarker(position, yaw);
        }

        // A crossing maps the center of the player's bounds, then restores feet on the new face.
        Vec3 body = layout.toCube(stored, position.add(0, halfHeight, 0));
        Face owner = PlanetLayout.owner(body.x, body.y, body.z);
        Vec3 marker = position;
        if (owner != stored) {
            marker = layout.toStorage(owner, body).subtract(0, halfHeight, 0);
            yaw = owner.yawFrom(stored, owner.unrotate(stored.rotate(look)));
        }
        return surfaceMarker(layout, center, marker, source, owner, yaw);
    }

    public static MapMarker fixedMarker(PlanetLayout layout, Vec3 center, Vec3 position, double yaw) {
        Face source = layout.region(Mth.floor(center.x), Mth.floor(center.z));
        Face face = layout.region(Mth.floor(position.x), Mth.floor(position.z));
        if (source == null || face == null || face == Face.SPACE || source == Face.SPACE) {
            return new MapMarker(position, yaw);
        }
        return surfaceMarker(layout, center, position, source, face, yaw);
    }

    private static MapMarker surfaceMarker(PlanetLayout layout, Vec3 center, Vec3 marker, Face source, Face owner, double yaw) {
        if (owner == source) return new MapMarker(marker, yaw);
        Vec3 cube = layout.toCube(owner, marker);
        double angle = Math.toRadians(yaw);
        Vec3 heading = owner.rotate(new Vec3(-Math.sin(angle), 0, Math.cos(angle)));
        Vec3 viewer = onPlane(layout.toCube(source, center), source.rotate(new Vec3(0, 1, 0)), layout.radius());
        Vec3 point = onPlane(cube, owner.rotate(new Vec3(0, 1, 0)), layout.radius());
        Route path = route(source, owner, viewer, point, layout.radius());
        marker = project(center, marker, source, viewer, path, point);
        heading = path.project(point.add(heading)).subtract(path.project(point));
        Vec3 local = source.unrotate(heading);
        return new MapMarker(marker, Math.toDegrees(Math.atan2(-local.x, local.z)));
    }

    private static Vec3 onPlane(Vec3 point, Vec3 normal, int radius) {
        return point.add(normal.scale(radius - point.dot(normal)));
    }

    private static Vec3 unfold(Vec3 source, Vec3 destination, Vec3 point, int radius) {
        double displacement = radius - point.dot(source);
        return point.add(source.add(destination).scale(displacement));
    }
}
