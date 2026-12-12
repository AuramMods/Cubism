package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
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
        var aim = PlanetMobTargeting.foldedArrowAim(skeleton, target, arrow);
        if (aim == null) arrow.shoot(x, y, z, speed, spread);
        else arrow.shoot(aim.x, aim.y, aim.z, speed, spread);
    }
}
