package dev.cubism.mixin;

import dev.cubism.client.PlanetFlight;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
public abstract class PlanetAirTravelMixin {
    @Redirect(method = "aiStep", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;travel(Lnet/minecraft/world/phys/Vec3;)V"))
    private void cubism$travelInAirFrame(LivingEntity entity, Vec3 input) {
        PlanetFlight.travel(entity, input);
    }

    @Redirect(method = {"travel", "handleRelativeFrictionAndCalculateMovement"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void cubism$collideInStorage(LivingEntity entity, MoverType type, Vec3 movement) {
        PlanetFlight.move(entity, type, movement);
    }
}
