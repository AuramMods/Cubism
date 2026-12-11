package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.world.entity.monster.Ghast$GhastShootFireballGoal")
public abstract class GhastShootFireballGoalMixin {
    @Shadow @Final private Ghast ghast;

    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/LivingEntity;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double cubism$measureFireballRange(LivingEntity target, Entity observer) {
        return PlanetMobTargeting.distanceToSqr(target, observer);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getX()D"))
    private double cubism$aimAtX(LivingEntity target) {
        return cubism$aimPoint(target, 0.5D).x;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getY(D)D"))
    private double cubism$aimAtY(LivingEntity target, double height) {
        return cubism$aimPoint(target, height).y;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getZ()D"))
    private double cubism$aimAtZ(LivingEntity target) {
        return cubism$aimPoint(target, 0.5D).z;
    }

    @Unique
    private Vec3 cubism$aimPoint(LivingEntity target, double height) {
        return PlanetMobTargeting.inFrame(ghast, new Vec3(target.getX(), target.getY(height), target.getZ()));
    }
}
