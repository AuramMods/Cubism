package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.worldgen.JigsawTerrain;
import dev.cubism.worldgen.NoisePlanetGenerator;
import dev.cubism.worldgen.PlanetLayers;
import dev.cubism.worldgen.PlanetSurfaceColumn;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldGenerationContext.class)
public abstract class PlanetHeightContextMixin implements PlanetLayers.Context, PlanetSurfaceColumn.Context {
    @Unique private PlanetLayers cubism$layers;
    @Unique private PlanetLayout cubism$surfaceLayout;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cubism$fromGenerator(ChunkGenerator generator, LevelHeightAccessor heights, CallbackInfo ci) {
        if (generator instanceof NoisePlanetGenerator planet) {
            JigsawTerrain jigsaw = JigsawTerrain.active();
            // Height-projected starts sample an offset above ground.
            if (jigsaw == null || !jigsaw.samplesRootOffset(generator)) cubism$layers = planet.layers();
            cubism$surfaceLayout = planet.surfaceLayout();
        }
    }

    @Override
    public PlanetLayers cubism$layers() {
        return cubism$layers;
    }

    @Override
    public PlanetLayout cubism$surfaceLayout() {
        return cubism$surfaceLayout;
    }
}
