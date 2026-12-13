package dev.cubism.mixin;

import dev.cubism.client.PlanetLook;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class PlanetLookMixin {
    // Shoulder Surfing owns LocalPlayer.turn and delegates ordinary mouse look to Entity.
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void cubism$turnWithHorizon(double dx, double dy, CallbackInfo callback) {
        if ((Object)this instanceof LocalPlayer player && PlanetLook.turn(player, dx, dy)) callback.cancel();
    }

    @ModifyArg(method = "moveRelative", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;getInputVector(Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;"), index = 2)
    private float cubism$walkWithHorizon(float yaw) {
        return (Object)this instanceof LocalPlayer player ? PlanetLook.walkYaw(player, yaw) : yaw;
    }
}
