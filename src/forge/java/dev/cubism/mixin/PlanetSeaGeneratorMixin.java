package dev.cubism.mixin;

import dev.cubism.worldgen.NoisePlanetGenerator;
import dev.cubism.worldgen.PlanetSea;
import java.util.function.Supplier;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class PlanetSeaGeneratorMixin {
    @Redirect(method = {"createNoiseChunk", "iterateNoiseColumn"}, at = @At(value = "INVOKE",
        target = "Ljava/util/function/Supplier;get()Ljava/lang/Object;"))
    private Object cubism$planetFluidPicker(Supplier<Aquifer.FluidPicker> supplier) {
        Aquifer.FluidPicker vanilla = supplier.get();
        if ((Object)this instanceof NoisePlanetGenerator generator && generator.sea() != null) {
            return new PlanetSea.Picker(generator.sea(), vanilla);
        }
        return vanilla;
    }
}
