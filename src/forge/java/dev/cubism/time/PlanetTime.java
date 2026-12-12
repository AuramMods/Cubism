package dev.cubism.time;

import dev.cubism.cube.PlanetLayout;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class PlanetTime {
    public static final int EDGE_BLEND = 32;
    private static final double INV_SQRT_2 = 1 / Math.sqrt(2);
    private static final double INV_SQRT_6 = 1 / Math.sqrt(6);

    private PlanetTime() {}

    public static Vec3 sunDirection(long ticks) {
        double phase = (Math.floorMod(ticks, 24000L) - 6000) * (2 * Math.PI / 24000);
        double u = Math.cos(phase) * INV_SQRT_6, v = Math.sin(phase) * INV_SQRT_2;
        return new Vec3(-u - v, 2 * u, -u + v);
    }

    public static float angle(PlanetLayout layout, Level level, Vec3 position) {
        long offset = offset(layout, position);
        return level.dimensionType().timeOfDay(level.getDayTime() + offset) * Mth.TWO_PI;
    }

    public static long offset(PlanetLayout layout, Vec3 position) {
        var face = layout.region(Mth.floor(position.x), Mth.floor(position.z));
        if (face == null) return 0;
        return offset(surfaceNormal(layout, face, position));
    }

    public static Vec3 surfaceNormal(PlanetLayout layout, PlanetLayout.Face face, Vec3 position) {
        var p = layout.toCube(face, position);
        double inner = layout.radius() - EDGE_BLEND;
        var normal = new Vec3(beyond(p.x, inner), beyond(p.y, inner), beyond(p.z, inner));
        return normal.lengthSqr() == 0 ? face.rotate(new Vec3(0, 1, 0)) : normal;
    }

    public static long offset(Vec3 normal) {
        // The reference sun orbits the (1,1,1) diagonal. The rounded normal blends adjacent solar phases.
        double u = (-normal.x + 2 * normal.y - normal.z) * INV_SQRT_6;
        double v = (-normal.x + normal.z) * INV_SQRT_2;
        return Math.round(-Math.atan2(v, u) * (24000 / (2 * Math.PI)));
    }

    private static double beyond(double value, double inner) {
        return value - Mth.clamp(value, -inner, inner);
    }

    public static int skyDarken(Level level, float angle) {
        double rain = 1 - level.getRainLevel(1) * 5.0 / 16;
        double thunder = 1 - level.getThunderLevel(1) * 5.0 / 16;
        double sunlight = 0.5 + 2 * Mth.clamp((double)Mth.cos(angle), -0.25, 0.25);
        return (int)((1 - sunlight * rain * thunder) * 11);
    }
}
