package dev.cubism.worldgen;

import java.util.Arrays;
import java.util.WeakHashMap;
import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** A column can repeatedly project onto the same point, even while its radial depth changes. */
final class SurfaceNoiseCache {
    private static final ThreadLocal<WeakHashMap<NormalNoise, SurfaceNoiseCache>> SAMPLERS =
        ThreadLocal.withInitial(WeakHashMap::new);
    private final double[] x = new double[256];
    private final double[] y = new double[256];
    private final double[] z = new double[256];
    private final double[] values = new double[256];

    private SurfaceNoiseCache() {
        Arrays.fill(x, Double.NaN);
    }

    static double sample(NoiseHolder holder, double x, double y, double z) {
        NormalNoise noise = holder.noise();
        if (noise == null) return 0;
        return SAMPLERS.get().computeIfAbsent(noise, unused -> new SurfaceNoiseCache()).value(noise, x, y, z);
    }

    private double value(NormalNoise noise, double sx, double sy, double sz) {
        long hash = Double.doubleToLongBits(sx) ^ Long.rotateLeft(Double.doubleToLongBits(sy), 21)
            ^ Long.rotateLeft(Double.doubleToLongBits(sz), 43);
        int slot = (int)(((hash ^ (hash >>> 31)) * 0x9e3779b97f4a7c15L) >>> 56);
        if (x[slot] == sx && y[slot] == sy && z[slot] == sz) return values[slot];
        x[slot] = sx;
        y[slot] = sy;
        z[slot] = sz;
        return values[slot] = noise.getValue(sx, sy, sz);
    }
}
