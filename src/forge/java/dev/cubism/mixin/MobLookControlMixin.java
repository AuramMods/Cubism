package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LookControl.class)
public abstract class MobLookControlMixin {
    @Shadow @Final protected Mob mob;

    @Redirect(method = "setLookAt(Lnet/minecraft/world/entity/Entity;)V", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/ai/control/LookControl;setLookAt(DDD)V"))
    private void cubism$aimAtFoldedEntity(LookControl control, double x, double y, double z) {
        var point = PlanetMobTargeting.inFrame(mob, new Vec3(x, y, z));
        control.setLookAt(point.x, point.y, point.z);
    }

    @Redirect(method = "setLookAt(Lnet/minecraft/world/entity/Entity;FF)V", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/ai/control/LookControl;setLookAt(DDDFF)V"))
    private void cubism$aimAtFoldedEntityWithLimits(LookControl control, double x, double y, double z,
                                                    float yawSpeed, float maxPitch) {
        var point = PlanetMobTargeting.inFrame(mob, new Vec3(x, y, z));
        control.setLookAt(point.x, point.y, point.z, yawSpeed, maxPitch);
    }
}
