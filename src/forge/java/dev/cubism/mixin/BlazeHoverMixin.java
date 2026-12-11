package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Blaze.class)
public abstract class BlazeHoverMixin {
    @Redirect(method = "customServerAiStep", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/LivingEntity;getEyeY()D"))
    private double cubism$targetHeightInBlazeFrame(LivingEntity target) {
        var eye = new Vec3(target.getX(), target.getEyeY(), target.getZ());
        return PlanetMobTargeting.inFrame((Blaze)(Object)this, eye).y;
    }
}
