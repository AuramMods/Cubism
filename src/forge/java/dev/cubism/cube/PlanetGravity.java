package dev.cubism.cube;

import dev.cubism.cube.PlanetLayout.Face;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class PlanetGravity {
    private static final Vec3 DOWN = new Vec3(0, -1, 0);
    private static final double TURN_RADIUS = 12;
    private PlanetGravity() {}

    /** Gravitational acceleration per unit of vanilla gravity, in the current storage frame. */
    public static Vec3 pull(PlanetLayout layout, Vec3 storage) {
        return pull(layout, storage, TURN_RADIUS);
    }

    public static Vec3 pull(PlanetLayout layout, Vec3 storage, double turnRadius) {
        return pull(layout, storage, turnRadius, false);
    }

    public static Vec3 playerUp(PlanetLayout layout, Vec3 center, boolean flying) {
        return pull(layout, center, TURN_RADIUS, flying).normalize().scale(-1);
    }

    private static Vec3 pull(PlanetLayout layout, Vec3 storage, double turnRadius, boolean flying) {
        Face face = layout.region(Mth.floor(storage.x), Mth.floor(storage.z));
        if (face == null) return DOWN;
        Vec3 cube = layout.toCube(face, storage);
        double max = Math.max(Math.abs(cube.x), Math.max(Math.abs(cube.y), Math.abs(cube.z)));
        // Widen the turn with altitude so creative flight follows a gentle arc over a corner.
        if (flying) turnRadius += 0.5 * Math.max(0, max - layout.radius());
        double top = layout.atmosphereTop();
        double core = levelCore(Math.abs(cube.x), Math.abs(cube.y), Math.abs(cube.z), turnRadius);
        Vec3 normal = new Vec3(inward(cube.x, core), inward(cube.y, core), inward(cube.z, core)).normalize();
        if (max <= top) return face.unrotate(normal);

        double distance = cube.length();
        Vec3 radial = cube.scale(-1 / distance);
        double exosphere = Math.sqrt(3) * top + 20;
        if (distance >= exosphere) {
            double t = Mth.clamp((distance - exosphere) / 120, 0, 1);
            return face.unrotate(radial.scale(1 - t * t * (3 - 2 * t)));
        }
        double t = (max - top) / (exosphere * max / distance - top);
        return face.unrotate(normal.lerp(radial, t).normalize());
    }

    private static double inward(double x, double core) {
        double d = x - Mth.clamp(x, -core, core);
        return -d * Math.sqrt(Math.abs(d));
    }

    private static double levelCore(double ax, double ay, double az, double radius) {
        double max = Math.max(ax, Math.max(ay, az));
        if (radius <= 0.0) {
            return max - 1.0E-6;
        }
        double mid = Math.max(Math.min(ax, ay), Math.min(Math.max(ax, ay), az));
        // Over the flat part of a level the box is the radius below the point.
        if (mid <= max - radius) {
            return max - radius;
        }
        if (power(ax) + power(ay) + power(az) <= power(radius)) {
            return 0.0;
        }
        // The distance to the box falls as the box grows: it is at least the radius at the low end, 0 at the high end.
        double low = Math.max(0.0, max - radius);
        double high = max;
        for (int i = 0; i < 40; i++) {
            double half = (low + high) * 0.5;
            if (boxPower(ax, ay, az, half) > power(radius)) {
                low = half;
            } else {
                high = half;
            }
        }
        return (low + high) * 0.5;
    }

    /** The norm distance from a point to the box, to the power 2.5. */
    private static double boxPower(double ax, double ay, double az, double half) {
        return power(Math.max(ax - half, 0.0)) + power(Math.max(ay - half, 0.0)) + power(Math.max(az - half, 0.0));
    }

    /** A value of at least 0 to the power 2.5, without the cost of {@link Math#pow}: the turn runs for every block shade. */
    private static double power(double value) {
        return value * value * Math.sqrt(value);
    }
}
