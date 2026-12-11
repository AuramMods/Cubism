package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal")
public abstract class BlazeAttackGoalMixin {
    @Shadow @Final private Blaze blaze;

    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/monster/Blaze;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double cubism$measureFireballRange(Blaze observer, Entity target) {
        return PlanetMobTargeting.distanceToSqr(observer, target);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/ai/control/MoveControl;setWantedPosition(DDDD)V"))
    private void cubism$moveTowardFoldedTarget(MoveControl control, double x, double y, double z, double speed) {
        var target = PlanetMobTargeting.inFrame(blaze, new Vec3(x, y, z));
        control.setWantedPosition(target.x, target.y, target.z, speed);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/LivingEntity;getX()D", ordinal = 1))
    private double cubism$fireballTargetX(LivingEntity target) {
        return cubism$aimPoint(target, 0.5D).x;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getY(D)D"))
    private double cubism$fireballTargetY(LivingEntity target, double height) {
        var aim = new Vec3(target.getX(), target.getY(height), target.getZ());
        var local = PlanetMobTargeting.inFrame(blaze, aim);
        // The muzzle is half a block above the aim origin, which can be beside the target across a fold.
        return local == aim ? aim.y : local.y - 0.5D;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/LivingEntity;getZ()D", ordinal = 1))
    private double cubism$fireballTargetZ(LivingEntity target) {
        return cubism$aimPoint(target, 0.5D).z;
    }

    @Unique
    private Vec3 cubism$aimPoint(LivingEntity target, double height) {
        return PlanetMobTargeting.inFrame(blaze, new Vec3(target.getX(), target.getY(height), target.getZ()));
    }
}
