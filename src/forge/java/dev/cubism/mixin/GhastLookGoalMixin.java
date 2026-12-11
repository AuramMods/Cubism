package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ghast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.world.entity.monster.Ghast$GhastLookGoal")
public abstract class GhastLookGoalMixin {
    @Shadow @Final private Ghast ghast;

    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/LivingEntity;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double cubism$measureLookRange(LivingEntity target, Entity observer) {
        return PlanetMobTargeting.distanceToSqr(target, observer);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getX()D"))
    private double cubism$lookAtX(LivingEntity target) {
        return PlanetMobTargeting.inFrame(ghast, target.position()).x;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getZ()D"))
    private double cubism$lookAtZ(LivingEntity target) {
        return PlanetMobTargeting.inFrame(ghast, target.position()).z;
    }
}
