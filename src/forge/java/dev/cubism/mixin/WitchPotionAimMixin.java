package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Witch.class)
public abstract class WitchPotionAimMixin {
    @Redirect(method = "performRangedAttack", at = @At(value = "INVOKE", target = "Ljava/lang/Math;sqrt(D)D"))
    private double cubism$distanceForPotionChoice(double squared, LivingEntity target, float charge) {
        var aim = cubism$foldedLead(target);
        return aim == null ? Math.sqrt(squared) : aim.horizontalDistance();
    }

    @Redirect(method = "performRangedAttack", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/projectile/ThrownPotion;shoot(DDDFF)V"))
    private void cubism$throwPotionAcrossFold(ThrownPotion potion, double x, double y, double z, float speed,
                                               float spread, LivingEntity target, float charge) {
        var aim = cubism$foldedLead(target);
        if (aim == null) potion.shoot(x, y, z, speed, spread);
        else potion.shoot(aim.x, aim.y + aim.horizontalDistance() * 0.2D, aim.z, speed, spread);
    }

    @Unique
    private @Nullable Vec3 cubism$foldedLead(LivingEntity target) {
        var witch = (Witch)(Object)this;
        if (witch.level() != target.level()) return null;
        var velocity = target.getDeltaMovement();
        var aim = new Vec3(target.getX() + velocity.x, target.getEyeY() - (double)1.1F, target.getZ() + velocity.z);
        var local = PlanetMobTargeting.inFrame(witch, aim);
        return local == aim ? null : local.subtract(witch.position());
    }
}
