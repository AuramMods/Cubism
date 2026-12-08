package dev.cubism.mixin;

import dev.cubism.client.PlanetCelestial;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FogRenderer.class)
public abstract class PlanetFogLightMixin {
    @Redirect(method = "setupColor", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private static float cubism$fogTime(ClientLevel level, float partialTick) {
        return PlanetCelestial.skyTime(level, partialTick);
    }

    @ModifyArg(method = "setupColor", at = @At(value = "INVOKE",
        target = "Lorg/joml/Vector3f;dot(Lorg/joml/Vector3fc;)F", remap = false))
    private static Vector3fc cubism$twilightDirection(Vector3fc direction) {
        var frame = PlanetCelestial.atCamera();
        if (frame == null) return direction;
        var sun = frame.light(1);
        sun.y = 0;
        return sun.lengthSquared() > 0 ? sun.normalize() : direction;
    }
}
