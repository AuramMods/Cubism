package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SnowGolem.class)
public abstract class SnowGolemAimMixin {
    @Redirect(method = "performRangedAttack", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/projectile/Snowball;shoot(DDDFF)V"))
    private void cubism$throwAcrossFold(Snowball snowball, double x, double y, double z, float speed,
                                         float spread, LivingEntity target, float charge) {
        var golem = (SnowGolem)(Object)this;
        var aim = new Vec3(target.getX(), target.getEyeY() - (double)1.1F, target.getZ());
        var local = PlanetMobTargeting.inFrame(golem, aim);
        if (local != aim) {
            x = local.x - golem.getX();
            z = local.z - golem.getZ();
            y = local.y - snowball.getY() + Math.sqrt(x * x + z * z) * (double)0.2F;
        }
        snowball.shoot(x, y, z, speed, spread);
    }
}
