package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WallClimberNavigation.class)
public abstract class WallClimberNavigationMixin extends GroundPathNavigation {
    protected WallClimberNavigationMixin(Mob mob, Level level) {
        super(mob, level);
    }

    @Redirect(method = "moveTo(Lnet/minecraft/world/entity/Entity;D)Z", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos cubism$climbTowardFoldedTarget(Entity target) {
        return PlanetMobTargeting.blockInFrame(mob, target);
    }
}
