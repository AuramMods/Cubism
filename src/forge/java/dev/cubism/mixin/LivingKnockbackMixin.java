package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
public abstract class LivingKnockbackMixin {
    @Redirect(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getX()D"))
    private double cubism$attackerX(Entity attacker) {
        return cubism$attackerInReceivingFrame(attacker).x;
    }

    @Redirect(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getZ()D"))
    private double cubism$attackerZ(Entity attacker) {
        return cubism$attackerInReceivingFrame(attacker).z;
    }

    @Unique
    private Vec3 cubism$attackerInReceivingFrame(Entity attacker) {
        var victim = (LivingEntity)(Object)this;
        var position = attacker.position();
        // Forge's knockback event and the hurt direction both use these offsets in the victim's frame.
        return attacker.level() == victim.level() ? PlanetMobTargeting.inFrame(victim, position) : position;
    }
}
