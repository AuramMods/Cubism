package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RangedCrossbowAttackGoal.class)
public abstract class RangedCrossbowAttackGoalMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/monster/Monster;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double cubism$measureCrossbowRange(Monster mob, Entity target) {
        return PlanetMobTargeting.distanceToSqr(mob, target);
    }
}
