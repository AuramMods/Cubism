package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractSkeleton.class)
public abstract class SkeletonBowMixin {
    @Redirect(method = "performRangedAttack", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V"))
    private void cubism$shootAtFoldedTarget(AbstractArrow arrow, double x, double y, double z, float speed,
                                            float spread, LivingEntity target, float charge) {
        var skeleton = (AbstractSkeleton)(Object)this;
        var aim = new Vec3(target.getX(), target.getY(1.0 / 3.0), target.getZ());
        var local = PlanetMobTargeting.inFrame(skeleton, aim);
        if (local != aim) {
            x = local.x - skeleton.getX();
            z = local.z - skeleton.getZ();
            y = local.y - arrow.getY() + Math.sqrt(x * x + z * z) * (double)0.2F;
        }
        arrow.shoot(x, y, z, speed, spread);
    }
}
