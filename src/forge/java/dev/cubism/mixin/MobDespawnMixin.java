package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Mob.class)
public abstract class MobDespawnMixin {
    // Player selection already uses folded distance. Apply the same geometry to the despawn thresholds.
    @Redirect(method = "checkDespawn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double cubism$despawnDistance(Entity player, Entity mob) {
        return PlanetMobTargeting.distanceToSqr(player, mob);
    }
}
