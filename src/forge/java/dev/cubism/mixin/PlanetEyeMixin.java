package dev.cubism.mixin;

import dev.cubism.seam.PlanetEyes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class PlanetEyeMixin {
    @Inject(method = "getEyePosition()Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
    private void cubism$eye(CallbackInfoReturnable<Vec3> callback) {
        if ((Object)this instanceof Player player) {
            Vec3 vanilla = callback.getReturnValue();
            Vec3 eye = PlanetEyes.position(player, vanilla, vanilla.y - player.getY());
            if (eye != vanilla) callback.setReturnValue(eye);
        }
    }

    @Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
    private void cubism$interpolatedEye(float partial, CallbackInfoReturnable<Vec3> callback) {
        if ((Object)this instanceof Player player) {
            Vec3 vanilla = callback.getReturnValue();
            Vec3 eye = PlanetEyes.position(player, vanilla, vanilla.y - player.getPosition(partial).y);
            if (eye != vanilla) callback.setReturnValue(eye);
        }
    }
}
