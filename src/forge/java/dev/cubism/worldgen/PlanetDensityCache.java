package dev.cubism.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Replaces the router's horizontal caches where the sampled surface also depends on storage Y. */
final class PlanetDensityCache implements DensityFunction.SimpleFunction {
    private static final ThreadLocal<Samples> SAMPLES = ThreadLocal.withInitial(Samples::new);
    private final DensityFunction input;
    private final Object key = new Object();
    private final int hash;

    PlanetDensityCache(DensityFunction input) {
        this.input = input;
        hash = input.hashCode();
    }

    @Override
    public double compute(FunctionContext ctx) {
        long pos = BlockPos.asLong(ctx.blockX(), ctx.blockY(), ctx.blockZ());
        Samples samples = SAMPLES.get();
        long mixed = (pos ^ Long.rotateLeft(pos, 23) ^ System.identityHashCode(this)) * 0x9e3779b97f4a7c15L;
        int slot = (int)(mixed >>> 51);
        if (samples.keys[slot] == key && samples.positions[slot] == pos) return samples.values[slot];
        double value = input.compute(ctx);
        samples.keys[slot] = key;
        samples.positions[slot] = pos;
        samples.values[slot] = value;
        return value;
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new PlanetDensityCache(input.mapAll(visitor)));
    }

    @Override public double minValue() { return input.minValue(); }
    @Override public double maxValue() { return input.maxValue(); }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return input.codec(); }
    @Override public int hashCode() { return hash; }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof PlanetDensityCache cache && input.equals(cache.input);
    }

    private static final class Samples {
        // Slots retain only the identity token, so an idle generation worker cannot retain a chunk or its seed.
        final Object[] keys = new Object[8192];
        final long[] positions = new long[keys.length];
        final double[] values = new double[keys.length];
    }
}
