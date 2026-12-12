package dev.cubism.mixin;

import dev.cubism.cube.PlanetSurfacePaths;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(CompassItemPropertyFunction.class)
public abstract class PlanetCompassMixin {
    @ModifyArg(method = "getRotationTowardsCompassTarget", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/item/CompassItemPropertyFunction;getAngleFromEntityToPos(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/BlockPos;)D"), index = 1)
    private BlockPos cubism$unfoldTarget(Entity entity, BlockPos target) {
        var layout = PlanetLayouts.of(entity.level());
        // The compass can also calculate bearings in a moving sublevel's frame.
        return layout == null ? target
            : BlockPos.containing(PlanetSurfacePaths.aim(layout, entity.position(), Vec3.atCenterOf(target)));
    }
}
