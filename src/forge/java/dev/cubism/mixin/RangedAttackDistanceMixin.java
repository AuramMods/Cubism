package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({RangedBowAttackGoal.class, RangedAttackGoal.class})
public abstract class RangedAttackDistanceMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;distanceToSqr(DDD)D"))
    private double cubism$measureRangedAttackDistance(Mob mob, double x, double y, double z) {
        var target = PlanetMobTargeting.inFrame(mob, new Vec3(x, y, z));
        return mob.distanceToSqr(target.x, target.y, target.z);
    }
}
