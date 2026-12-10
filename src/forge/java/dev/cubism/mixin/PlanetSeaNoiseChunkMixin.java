package dev.cubism.mixin;

import dev.cubism.worldgen.PlanetSea;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NoiseChunk.class)
public abstract class PlanetSeaNoiseChunkMixin {
    @Shadow @Final @Mutable private Aquifer aquifer;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void cubism$useColumnSea(int cellCount, RandomState random, int x, int z, NoiseSettings shape,
                                    DensityFunctions.BeardifierOrMarker beardifier, NoiseGeneratorSettings settings,
                                    Aquifer.FluidPicker picker, Blender blender, CallbackInfo ci) {
        if (settings.isAquifersEnabled() && picker instanceof PlanetSea.Picker planet) aquifer = planet.wrap(aquifer);
    }
}
