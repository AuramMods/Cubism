package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.worldgen.PlanetSurfaceColumn;
import net.minecraft.core.Registry;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.BlockColumn;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.SurfaceSystem;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SurfaceSystem.class)
public abstract class PlanetHoodooMixin {
    @Shadow
    private void erodedBadlandsExtension(BlockColumn column, int x, int z, int height, LevelHeightAccessor heights) {
        throw new AssertionError();
    }

    @Redirect(method = "buildSurface", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/levelgen/SurfaceSystem;erodedBadlandsExtension(Lnet/minecraft/world/level/chunk/BlockColumn;IIILnet/minecraft/world/level/LevelHeightAccessor;)V"))
    private void cubism$anchorHoodoo(SurfaceSystem system, BlockColumn column, int x, int z, int height,
                                   LevelHeightAccessor heights, RandomState random, BiomeManager biomes,
                                   Registry<Biome> registry, boolean legacy, WorldGenerationContext context,
                                   ChunkAccess chunk, NoiseChunk noise, SurfaceRules.RuleSource rules) {
        var layout = ((PlanetSurfaceColumn.Context)context).cubism$surfaceLayout();
        if (layout == null) {
            erodedBadlandsExtension(column, x, z, height, heights);
            return;
        }
        int floor = layout.firstOwnedY(x, z);
        // The vanilla extension can fill a wholly empty column after wedge clipping.
        if (height <= floor) return;
        int u = x - layout.offsetX(layout.region(x, z));
        int distance = Math.max(Math.abs(u), Math.abs(z));
        double taper = Mth.clamp((layout.radius() - distance) / (double)PlanetLayout.TERRAIN_ROUNDING, 0, 1);
        if (taper > 0) erodedBadlandsExtension(new PlanetSurfaceColumn(column, floor, taper), x, z, height, heights);
    }

    @Redirect(method = "erodedBadlandsExtension", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(DD)D", ordinal = 1))
    private double cubism$taperHoodoo(double height, double limit, BlockColumn column, int x, int z,
                                      int surface, LevelHeightAccessor heights) {
        double cap = Math.min(height, limit);
        return column instanceof PlanetSurfaceColumn planet ? cap * planet.taper() : cap;
    }
}
