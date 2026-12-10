package dev.cubism.mixin;

import dev.cubism.cube.PlanetSurfacePaths;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets = "org.violetmoon.quark.content.tweaks.client.item.CompassAnglePropertyFunction", remap = false)
public abstract class QuarkCompassMixin {
    @ModifyArgs(method = "getAngleToPosition", at = @At(value = "INVOKE", target = "Ljava/lang/Math;atan2(DD)D"))
    private void cubism$unfoldBearing(Args angle, Entity viewer, BlockPos target) {
        var layout = PlanetLayouts.of(viewer.level());
        if (layout == null) return;

        var origin = viewer.position();
        // Quark's compass uses the block corner and handles calibration before it reaches the bearing.
        var point = PlanetSurfacePaths.aim(layout, origin, Vec3.atLowerCornerOf(target));
        angle.setAll(point.z - origin.z, point.x - origin.x);
    }
}
