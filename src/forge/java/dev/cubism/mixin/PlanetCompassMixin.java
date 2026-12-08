package dev.cubism.mixin;

import dev.cubism.cube.PlanetSurfacePaths;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CompassItemPropertyFunction.class)
public abstract class PlanetCompassMixin {
    @ModifyVariable(method = "getAngleFromEntityToPos", at = @At("STORE"), ordinal = 0)
    private Vec3 cubism$unfoldTarget(Vec3 target, Entity entity) {
        var layout = PlanetLayouts.of(entity.level());
        return layout == null ? target : PlanetSurfacePaths.aim(layout, entity.position(), target);
    }
}
