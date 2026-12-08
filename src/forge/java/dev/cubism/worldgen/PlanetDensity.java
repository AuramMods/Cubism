package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.phys.Vec3;

/** Runtime nodes belong to one generator. Its save codec stores the original registered settings. */
record PlanetDensity(PlanetLayout layout, PlanetLayers layers, DensityFunction input) implements DensityFunction {
    static NoiseGeneratorSettings fold(NoiseGeneratorSettings settings, PlanetLayout layout, PlanetLayers layers) {
        var router = settings.noiseRouter().mapAll(node -> {
            if (node instanceof DensityFunctions.MarkerOrMarked marker
                && (marker.type() == DensityFunctions.Marker.Type.FlatCache || marker.type() == DensityFunctions.Marker.Type.Cache2D)) {
                // Along the rounded edge a change in storage height also changes the climate sample.
                return new PlanetDensityCache(marker.wrapped());
            }
            if (node instanceof DensityFunctions.Noise || node instanceof DensityFunctions.ShiftNoise
                || node instanceof DensityFunctions.ShiftedNoise || node instanceof DensityFunctions.YClampedGradient
                || node instanceof DensityFunctions.WeirdScaledSampler || node instanceof BlendedNoise) return new PlanetDensity(layout, layers, node);
            return node;
        });
        return new NoiseGeneratorSettings(settings.noiseSettings(), settings.defaultBlock(), settings.defaultFluid(), router,
            settings.surfaceRule(), settings.spawnTarget(), settings.seaLevel(), settings.disableMobGeneration(),
            settings.isAquifersEnabled(), settings.oreVeinsEnabled(), settings.useLegacyRandomSource());
    }

    @Override
    public double compute(FunctionContext ctx) {
        int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
        Face face = layout.region(x, z);
        if (face == null || face == Face.SPACE) return input.compute(ctx);
        int u = x - layout.offsetX(face);
        int h = y - layout.centerY();
        if (input instanceof DensityFunctions.YClampedGradient gradient) {
            int crust = Math.min(128, layout.radius());
            Vec3 cube = new Vec3(u, h, z);
            Vec3 nearest = nearestCore(cube);
            double outer = cube.distanceTo(nearest);
            double inner = Math.min(0, Math.max(Math.abs(u), Math.max(Math.abs(h), Math.abs(z))) - (layout.radius() - 16));
            double depth = 16 - outer - inner;
            double virtualDepth = depth;
            // Preserve shallow rivers and squeeze the rest of the vanilla crust toward the core on small planets.
            int shallow = Math.min(16, crust / 4);
            if (layers != null) virtualDepth = layers.vanillaDepth(depth);
            else if (depth > shallow) virtualDepth = Math.min(128, shallow + (depth - shallow) * (128.0 - shallow) / (crust - shallow));
            return Mth.clampedMap(PlanetLayout.SURFACE_Y - virtualDepth, gradient.fromY(), gradient.toY(),
                gradient.fromValue(), gradient.toValue());
        }
        if (input instanceof DensityFunctions.ShiftNoise shift) {
            Vec3 p = surface(face, u, h, z).scale(0.25);
            if (shift instanceof DensityFunctions.ShiftB) return 4 * SurfaceNoiseCache.sample(shift.offsetNoise(), p.z, p.x, p.y);
            return 4 * SurfaceNoiseCache.sample(shift.offsetNoise(), p.x, p.y, p.z);
        }
        if (input instanceof DensityFunctions.ShiftedNoise shifted) {
            Vec3 p = shifted.yScale() == 0 ? surface(face, u, h, z) : face.rotate(new Vec3(u, h, z));
            double sy = shifted.yScale() == 0 ? shifted.xzScale() : shifted.yScale();
            double sx = p.x * shifted.xzScale() + shifted.shiftX().compute(ctx);
            double vertical = p.y * sy + shifted.shiftY().compute(ctx);
            double sz = p.z * shifted.xzScale() + shifted.shiftZ().compute(ctx);
            return shifted.yScale() == 0 ? SurfaceNoiseCache.sample(shifted.noise(), sx, vertical, sz)
                : shifted.noise().getValue(sx, vertical, sz);
        }
        if (input instanceof DensityFunctions.WeirdScaledSampler sampler) {
            Vec3 cube = face.rotate(new Vec3(u, h, z));
            return sampler.transform(new SinglePointContext((int)cube.x, (int)cube.y, (int)cube.z), sampler.input().compute(ctx));
        }
        if (input instanceof DensityFunctions.Noise noise) {
            if (noise.yScale() == 0 || noise.yScale() == noise.xzScale()) {
                Vec3 p = noise.yScale() == 0 ? surface(face, u, h, z) : face.rotate(new Vec3(u, h, z));
                if (noise.yScale() == 0) return SurfaceNoiseCache.sample(noise.noise(),
                    p.x * noise.xzScale(), p.y * noise.xzScale(), p.z * noise.xzScale());
                return noise.noise().getValue(p.x * noise.xzScale(), p.y * noise.xzScale(), p.z * noise.xzScale());
            }
        }
        if (h - Math.max(Math.abs(u), Math.abs(z)) >= 16) return input.compute(ctx);
        return blend(face.rotate(new Vec3(u, h, z)));
    }

    private Vec3 nearestCore(Vec3 cube) {
        int r = layout.radius() - 16;
        return new Vec3(Mth.clamp(cube.x, -r, r), Mth.clamp(cube.y, -r, r), Mth.clamp(cube.z, -r, r));
    }

    private Vec3 surface(Face face, int u, int h, int z) {
        Vec3 cube = face.rotate(new Vec3(u, h, z));
        Vec3 core = nearestCore(cube);
        Vec3 delta = cube.subtract(core);
        double length = delta.length();
        if (length > 0) return core.add(delta.scale(16 / length));
        Face nearestFace = PlanetLayout.owner(cube.x, cube.y, cube.z);
        Vec3 local = nearestFace.unrotate(cube);
        return nearestFace.rotate(new Vec3(local.x, layout.radius(), local.z));
    }

    private double blend(Vec3 cube) {
        double biggest = Math.max(Math.abs(cube.x), Math.max(Math.abs(cube.y), Math.abs(cube.z)));
        double wx = Math.max(0, 16 - (biggest - Math.abs(cube.x)));
        double wy = Math.max(0, 16 - (biggest - Math.abs(cube.y)));
        double wz = Math.max(0, 16 - (biggest - Math.abs(cube.z)));
        return (weighted(cube, cube.x >= 0 ? Face.EAST : Face.WEST, wx)
            + weighted(cube, cube.y >= 0 ? Face.UP : Face.DOWN, wy)
            + weighted(cube, cube.z >= 0 ? Face.SOUTH : Face.NORTH, wz)) / (wx + wy + wz);
    }

    private double weighted(Vec3 cube, Face face, double weight) {
        if (weight == 0) return 0;
        Vec3 local = face.unrotate(cube);
        return weight * input.compute(new SinglePointContext((int)local.x + layout.offsetX(face),
            (int)local.y + layout.centerY(), (int)local.z));
    }

    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        provider.fillAllDirectly(values, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new PlanetDensity(layout, layers, input.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return input.minValue();
    }

    @Override
    public double maxValue() {
        return input.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return input.codec();
    }

}
