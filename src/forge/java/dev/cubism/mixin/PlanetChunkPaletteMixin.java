package dev.cubism.mixin;

import dev.cubism.client.PlanetChunkRefresh;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(PalettedContainer.class)
public abstract class PlanetChunkPaletteMixin {
    @ModifyArg(method = "read", index = 0, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/chunk/PalettedContainer;createOrReuseData(Lnet/minecraft/world/level/chunk/PalettedContainer$Data;I)Lnet/minecraft/world/level/chunk/PalettedContainer$Data;"))
    private PalettedContainer.Data<?> cubism$keepPublishedPalette(PalettedContainer.Data<?> current) {
        // The map worker can still read the previous palette while the packet is decoded.
        return PlanetChunkRefresh.inProgress() ? null : current;
    }
}
