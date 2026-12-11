package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TargetGoal.class)
public abstract class TargetGoalMixin {
    @Redirect(method = "canContinueToUse", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/Mob;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double cubism$keepTargetInPhysicalRange(Mob mob, Entity target) {
        if (mob.level() != target.level()) return mob.distanceToSqr(target);
        var position = target.position();
        var projected = PlanetMobTargeting.inFrame(mob, position);
        return projected == position ? mob.distanceToSqr(target) : mob.distanceToSqr(projected);
    }
}
