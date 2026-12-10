package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

public final class PlanetSea {
    private static final int CELL_WIDTH = 16;
    private static final int BARRIER_RANGE = 24;
    private static final int SURFACE_DEPTH = 8;
    private static final int DRY = DimensionType.MIN_Y * 2;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final PlanetLayout layout;
    private final BlockState fluid;
    private final int seaLevel;
    private final int coreRadius;
    private final double contour;

    PlanetSea(PlanetLayout layout, NoiseGeneratorSettings settings) {
        this.layout = layout;
        fluid = settings.defaultFluid();
        seaLevel = settings.seaLevel();
        coreRadius = layout.radius() - PlanetLayout.TERRAIN_ROUNDING;
        contour = PlanetLayout.TERRAIN_ROUNDING + (double)seaLevel - PlanetLayout.SURFACE_Y;
    }

    private int levelAt(int u, int v) {
        if (contour <= 0) return Math.max(u, v) <= coreRadius + contour ? seaLevel : DRY;
        if (u <= coreRadius && v <= coreRadius) return seaLevel;
        double du = Math.max(u - coreRadius, 0);
        double dv = Math.max(v - coreRadius, 0);
        double rise = contour * contour - du * du - dv * dv;
        return rise < 0 ? DRY : (int)Math.ceil(layout.centerY() + coreRadius + Math.sqrt(rise));
    }

    public record Picker(PlanetSea sea, Aquifer.FluidPicker vanilla) implements Aquifer.FluidPicker {
        @Override
        public Aquifer.FluidStatus computeFluid(int x, int y, int z) {
            Aquifer.FluidStatus original = vanilla.computeFluid(x, y, z);
            if (y < Math.min(-54, sea.seaLevel)) return original;
            Face face = sea.layout.region(x, z);
            if (face == null || face == Face.SPACE) return original;
            int level = sea.levelAt(Math.abs(x - sea.layout.offsetX(face)), Math.abs(z));
            return level == sea.seaLevel ? original : new Aquifer.FluidStatus(level, sea.fluid);
        }

        public Aquifer wrap(Aquifer cells) {
            return new Aquifer() {
                private boolean schedule;

                @Override
                public BlockState computeSubstance(DensityFunction.FunctionContext pos, double density) {
                    BlockState original = cells.computeSubstance(pos, density);
                    schedule = cells.shouldScheduleFluidUpdate();
                    int y = pos.blockY();
                    if (density > 0 || y < sea.seaLevel - BARRIER_RANGE || y >= sea.seaLevel
                        || original != null && original.is(Blocks.LAVA) && !sea.fluid.is(Blocks.LAVA)) return original;
                    int x = pos.blockX(), v = Math.abs(pos.blockZ());
                    Face face = sea.layout.region(x, pos.blockZ());
                    if (face == null || face == Face.SPACE) return original;
                    int u = Math.abs(x - sea.layout.offsetX(face));
                    if (Math.max(u, v) <= sea.coreRadius - CELL_WIDTH) return original;

                    // The closest aquifer cell can be on a different part of the rounded contour.
                    int level = sea.levelAt(u, v);
                    if (y >= level) {
                        if (original == null || original.is(sea.fluid.getBlock())) return AIR;
                    } else if (y >= level - SURFACE_DEPTH || original == null && y >= level - BARRIER_RANGE) {
                        schedule |= original != sea.fluid && !sea.fluid.getFluidState().isEmpty();
                        return sea.fluid;
                    }
                    return original;
                }

                @Override
                public boolean shouldScheduleFluidUpdate() {
                    return schedule;
                }
            };
        }
    }
}
