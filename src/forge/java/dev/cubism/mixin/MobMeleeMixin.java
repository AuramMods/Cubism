package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Mob.class)
public abstract class MobMeleeMixin {
    @ModifyArg(method = "getPerceivedTargetDistanceSquareForMeleeAttack", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/Mob;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
    private Vec3 cubism$measureFoldedMeleeReach(Vec3 point) {
        return PlanetMobTargeting.inFrame((Mob)(Object)this, point);
    }

    @Redirect(method = "doHurtTarget", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private void cubism$attackKnockback(LivingEntity receiver, double strength, double x, double z) {
        PlanetMobTargeting.attackKnockback((Mob)(Object)this, receiver, strength, x, z);
    }
}
