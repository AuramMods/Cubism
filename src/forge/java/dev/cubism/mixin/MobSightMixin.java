package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class MobSightMixin {
    @ModifyVariable(method = "hasLineOfSight", at = @At("STORE"), ordinal = 1)
    private Vec3 cubism$foldSightRay(Vec3 target) {
        var observer = (LivingEntity)(Object)this;
        // Vanilla clips against the level in the observer's frame, where seam blocks already resolve to their owner.
        return observer instanceof Mob ? PlanetMobTargeting.inFrame(observer, target) : target;
    }
}
