package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BehaviorUtils.class)
public abstract class BehaviorAttackRangeMixin {
    @Redirect(method = "isWithinAttackRange", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/Mob;closerThan(Lnet/minecraft/world/entity/Entity;D)Z"))
    private static boolean cubism$measureRangedAttackDistance(Mob mob, Entity target, double range) {
        if (!PlanetMobTargeting.acrossFold(mob, target)) return mob.closerThan(target, range);
        return PlanetMobTargeting.distanceToSqr(mob, target) < range * range;
    }
}
