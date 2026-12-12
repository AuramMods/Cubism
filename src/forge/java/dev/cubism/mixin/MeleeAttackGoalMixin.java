package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MeleeAttackGoal.class)
public abstract class MeleeAttackGoalMixin {
    @Shadow @Final protected PathfinderMob mob;
    @Shadow protected abstract double getAttackReachSqr(LivingEntity target);

    @Redirect(method = "canUse", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/PathfinderMob;distanceToSqr(DDD)D"))
    private double cubism$startMeleeAtTheSeam(PathfinderMob attacker, double x, double y, double z) {
        var point = PlanetMobTargeting.inFrame(attacker, new Vec3(x, y, z));
        return attacker.distanceToSqr(point.x, point.y, point.z);
    }

    @Inject(method = "checkAndPerformAttack", at = @At("HEAD"), cancellable = true)
    private void cubism$checkSeamObstruction(LivingEntity target, double distance, CallbackInfo callback) {
        if (distance <= getAttackReachSqr(target) && PlanetMobTargeting.acrossFold(mob, target)
                && !mob.getSensing().hasLineOfSight(target)) callback.cancel();
    }
}
