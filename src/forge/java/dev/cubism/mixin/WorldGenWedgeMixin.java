package dev.cubism.mixin;

import dev.cubism.worldgen.NoisePlanetGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenWedgeMixin {
    @Inject(method = "ensureCanWrite", at = @At("HEAD"), cancellable = true)
    private void cubism$clipFeatures(BlockPos pos, CallbackInfoReturnable<Boolean> callback) {
        var level = ((WorldGenRegion)(Object)this).getLevel();
        if (level.getChunkSource().getGenerator() instanceof NoisePlanetGenerator planet
            && pos.getY() < planet.layout().firstOwnedY(pos.getX(), pos.getZ())) callback.setReturnValue(false);
    }
}
