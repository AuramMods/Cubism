package dev.cubism.mixin;

import dev.cubism.worldgen.NoisePlanetGenerator;
import dev.cubism.worldgen.PlanetLayers;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldGenerationContext.class)
public abstract class PlanetHeightContextMixin implements PlanetLayers.Context {
    @Unique private PlanetLayers cubism$layers;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cubism$fromGenerator(ChunkGenerator generator, LevelHeightAccessor heights, CallbackInfo ci) {
        if (generator instanceof NoisePlanetGenerator planet) cubism$layers = planet.layers();
    }

    @Override
    public PlanetLayers cubism$layers() {
        return cubism$layers;
    }
}
