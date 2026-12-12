package dev.cubism.mixin;

import dev.cubism.client.PlanetCelestial;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientLevel.class)
public abstract class PlanetSkyLightMixin {
    @Redirect(method = {"getSkyDarken(F)F", "getSkyColor", "getCloudColor", "getStarBrightness"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private float cubism$solarTime(ClientLevel level, float partialTick) {
        return PlanetCelestial.skyTime(level, partialTick);
    }
}
