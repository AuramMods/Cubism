package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TargetingConditions.class)
public abstract class TargetingConditionsMixin {
    @Redirect(method = "test", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/LivingEntity;distanceToSqr(DDD)D"))
    private double cubism$rangeInObserverFrame(LivingEntity observer, double x, double y, double z) {
        if (!(observer instanceof Mob)) return observer.distanceToSqr(x, y, z);
        var point = PlanetMobTargeting.inFrame(observer, new Vec3(x, y, z));
        return observer.distanceToSqr(point.x, point.y, point.z);
    }
}
