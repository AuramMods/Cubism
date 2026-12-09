package dev.cubism.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.cubism.cube.PlanetLayout;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.phys.Vec3;

record PlanetClimate(int temperature, int humidity, Mode mode) {
    enum Mode implements StringRepresentable {
        EVEN("even"), POLES("poles");

        private final String name;
        Mode(String name) { this.name = name; }
        public String getSerializedName() { return name; }
    }

    static final PlanetClimate DEFAULT = new PlanetClimate(0, 0, Mode.EVEN);
    private static final Codec<Integer> SHIFT = Codec.intRange(-100, 100);
    static final MapCodec<PlanetClimate> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        PlanetGenerator.setting("temperature", SHIFT, 0).forGetter(PlanetClimate::temperature),
        PlanetGenerator.setting("humidity", SHIFT, 0).forGetter(PlanetClimate::humidity),
        PlanetGenerator.setting("climate", StringRepresentable.fromEnum(Mode::values), Mode.EVEN).forGetter(PlanetClimate::mode)
    ).apply(instance, PlanetClimate::new));

    NoiseRouter apply(NoiseRouter router, PlanetLayout layout) {
        if (equals(DEFAULT)) return router;
        var heat = shift(router.temperature(), temperature);
        if (mode == Mode.POLES) heat = DensityFunctions.add(heat, new Latitude(layout));
        return new NoiseRouter(router.barrierNoise(), router.fluidLevelFloodednessNoise(), router.fluidLevelSpreadNoise(),
            router.lavaNoise(), heat, shift(router.vegetation(), humidity), router.continents(), router.erosion(),
            router.depth(), router.ridges(), router.initialDensityWithoutJaggedness(), router.finalDensity(),
            router.veinToggle(), router.veinRidged(), router.veinGap());
    }

    private static DensityFunction shift(DensityFunction input, int hundredths) {
        return hundredths == 0 ? input : DensityFunctions.add(input, DensityFunctions.constant(hundredths / 100.0F));
    }

    private record Latitude(PlanetLayout layout) implements DensityFunction.SimpleFunction {
        private static final KeyDispatchDataCodec<Latitude> CODEC = KeyDispatchDataCodec.of(Codec.intRange(7, 62500)
            .fieldOf("diameter_chunks").xmap(size -> new Latitude(new PlanetLayout(size)), latitude -> latitude.layout.diameterChunks()));

        public double compute(FunctionContext ctx) {
            // The climate sampler supplies the block origin of each four-block biome cell.
            int x = ctx.blockX() + 2, y = ctx.blockY() + 2, z = ctx.blockZ() + 2;
            var face = layout.region(x, z);
            if (face == null || face == PlanetLayout.Face.SPACE) return 0;
            var cube = face.rotate(new Vec3(x - layout.offsetX(face), y - layout.centerY(), z));
            double length = cube.length();
            if (length == 0) return 0;
            // Latitude is measured from the sun's rotation axis through two opposite corners.
            double sine = Math.abs(cube.x + cube.y + cube.z) / (Math.sqrt(3) * length);
            return 0.45 - 1.20 * Math.min(sine, 1);
        }

        public double minValue() { return -0.75; }
        public double maxValue() { return 0.45; }
        public KeyDispatchDataCodec<Latitude> codec() { return CODEC; }
    }
}
