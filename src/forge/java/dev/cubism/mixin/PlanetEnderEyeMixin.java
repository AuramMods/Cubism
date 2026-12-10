package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.cube.PlanetSurfacePaths;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EyeOfEnder.class)
public abstract class PlanetEnderEyeMixin {
    @Shadow private double tx;
    @Shadow private double ty;
    @Shadow private double tz;
    @Unique private BlockPos cubism$target;
    @Unique private Face cubism$face;

    @Inject(method = "signalTo", at = @At("TAIL"))
    private void cubism$aimAcrossFolds(BlockPos target, CallbackInfo callback) {
        var eye = (EyeOfEnder)(Object)this;
        var layout = PlanetLayouts.of(eye.level());
        if (layout == null) return;
        cubism$target = target.immutable();
        cubism$face = layout.region(eye.getBlockX(), eye.getBlockZ());
        if (cubism$face != layout.region(target.getX(), target.getZ())) cubism$aim(eye, layout);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void cubism$keepAimOnNewFace(CallbackInfo callback) {
        if (cubism$target == null) return;
        var eye = (EyeOfEnder)(Object)this;
        var layout = PlanetLayouts.of(eye.level());
        if (layout == null) return;
        Face face = layout.region(eye.getBlockX(), eye.getBlockZ());
        if (face != cubism$face) {
            cubism$face = face;
            // Rebase the waypoint while keeping the same flight lifetime and drop decision.
            cubism$aim(eye, layout);
        }
    }

    @Unique
    private void cubism$aim(EyeOfEnder eye, PlanetLayout layout) {
        Vec3 target = PlanetSurfacePaths.aim(layout, eye.position(), Vec3.atLowerCornerOf(cubism$target));
        Vec3 horizontal = target.subtract(eye.position()).multiply(1, 0, 1);
        if (horizontal.horizontalDistanceSqr() > 144) {
            Vec3 waypoint = eye.position().add(horizontal.normalize().scale(12));
            tx = waypoint.x;
            ty = eye.getY() + 8;
            tz = waypoint.z;
        } else {
            tx = target.x;
            ty = target.y;
            tz = target.z;
        }
    }
}
