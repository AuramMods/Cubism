package dev.cubism.client;

import dev.cubism.cube.PlanetLayout;
import net.minecraft.Util;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

// The storage up that shader packs measure the sun against turns 90 degrees at a seam. The sky follows
// the rounded normal of PlanetTime instead. A critically damped spring eases that direction at frame
// rate, so a sudden change plays out over about five seconds, and a turn back starts from the current sky.
final class PlanetSkyUp {
    // (1 + wt)e^-wt leaves 5% of a step after five seconds.
    private static final double RATE = 0.95;
    // The chord to an opposite face passes through the center, where it has no direction.
    private static final double MIN_COS = -0.5;
    private static ResourceKey<Level> dimension;
    private static PlanetLayout layout;
    private static Vec3 position = Vec3.ZERO, velocity = Vec3.ZERO;
    private static long time;

    private PlanetSkyUp() {}

    static Vec3 ease(ResourceKey<Level> level, PlanetLayout planet, Vec3 target) {
        long now = Util.getNanos();
        if (!level.equals(dimension) || planet != layout || position.normalize().dot(target) < MIN_COS) {
            dimension = level;
            layout = planet;
            position = target;
            velocity = Vec3.ZERO;
            time = now;
            return target;
        }
        double dt = Math.min((now - time) * 1.0E-9, 10);
        time = now;
        // Exact for a target that holds still over the step, so repeated calls in one frame agree.
        Vec3 offset = position.subtract(target);
        Vec3 drive = velocity.add(offset.scale(RATE));
        double decay = Math.exp(-RATE * dt);
        position = target.add(offset.add(drive.scale(dt)).scale(decay));
        velocity = velocity.subtract(drive.scale(RATE * dt)).scale(decay);
        return position.normalize();
    }
}
