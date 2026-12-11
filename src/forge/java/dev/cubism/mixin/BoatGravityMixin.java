package dev.cubism.mixin;

import dev.cubism.cube.PlanetGravity;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Boat.class)
public abstract class BoatGravityMixin {
    @Shadow private Boat.Status status;

    @Inject(method = "floatBoat", at = @At("TAIL"))
    private void cubism$turnAirborneGravity(CallbackInfo callback) {
        Boat boat = (Boat)(Object)this;
        if (status != Boat.Status.IN_AIR || boat.isNoGravity()) return;
        var layout = PlanetLayouts.of(boat.level());
        if (layout == null) return;
        var correction = PlanetGravity.pull(layout, boat.position()).add(0.0, 1.0, 0.0).scale(0.04F);
        boat.setDeltaMovement(boat.getDeltaMovement().add(correction));
    }

    @Inject(method = "isUnderwater", at = @At("HEAD"), cancellable = true)
    private void cubism$checkWaterOverHullCenter(CallbackInfoReturnable<Boat.Status> callback) {
        Boat boat = (Boat)(Object)this;
        var layout = PlanetLayouts.of(boat.level());
        if (layout == null) return;
        var face = layout.region(boat.getBlockX(), boat.getBlockZ());
        if (face == null || face == Face.SPACE) return;
        int distance = Math.max(Math.abs(boat.getBlockX() - layout.offsetX(face)), Math.abs(boat.getBlockZ()));
        if (distance <= layout.radius() - PlanetLayout.TERRAIN_ROUNDING) return;

        // A rising step under the bow should lift the boat without submerging the whole hull.
        double top = boat.getBoundingBox().maxY;
        var pos = BlockPos.containing(boat.getX(), top, boat.getZ());
        var water = boat.level().getFluidState(pos);
        if (boat.canBoatInFluid(water) && top + 0.001 < pos.getY() + water.getHeight(boat.level(), pos)) {
            callback.setReturnValue(water.isSource() ? Boat.Status.UNDER_WATER : Boat.Status.UNDER_FLOWING_WATER);
        } else {
            callback.setReturnValue(null);
        }
    }
}
