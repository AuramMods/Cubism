package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(LivingEntity.class)
public abstract class ShieldFacingMixin {
    @ModifyVariable(method = "isDamageSourceBlocked", at = @At("STORE"), ordinal = 0,
        slice = @Slice(from = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/damagesource/DamageSource;getSourcePosition()Lnet/minecraft/world/phys/Vec3;")))
    private Vec3 cubism$shieldSourceInFrame(Vec3 position, DamageSource damage) {
        if (position == null) return null;
        var defender = (LivingEntity)(Object)this;
        var source = damage.getDirectEntity();
        if (source != null && source.level() != defender.level()) return position;
        return PlanetMobTargeting.inFrame(defender, position);
    }
}
