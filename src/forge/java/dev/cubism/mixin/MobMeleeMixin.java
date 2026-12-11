package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Mob.class)
public abstract class MobMeleeMixin {
    @ModifyArg(method = "getPerceivedTargetDistanceSquareForMeleeAttack", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/Mob;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
    private Vec3 cubism$measureFoldedMeleeReach(Vec3 point) {
        return PlanetMobTargeting.inFrame((Mob)(Object)this, point);
    }
}
