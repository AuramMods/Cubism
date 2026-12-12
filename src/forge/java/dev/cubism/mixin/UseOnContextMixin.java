package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(UseOnContext.class)
public abstract class UseOnContextMixin {
    @Shadow @Final private BlockHitResult hitResult;

    @Inject(method = "getClickedFace", at = @At("RETURN"), cancellable = true)
    private void cubism$turnClickedSide(CallbackInfoReturnable<Direction> callback) {
        var turn = cubism$hitFrame();
        if (turn != null) callback.setReturnValue(turn.direction(callback.getReturnValue()));
    }

    @Inject(method = "getClickLocation", at = @At("RETURN"), cancellable = true)
    private void cubism$turnClickPosition(CallbackInfoReturnable<Vec3> callback) {
        var turn = cubism$hitFrame();
        if (turn != null) callback.setReturnValue(turn.hit(hitResult).getLocation());
    }

    @Inject(method = "getHorizontalDirection", at = @At("RETURN"), cancellable = true)
    private void cubism$turnHorizontalLook(CallbackInfoReturnable<Direction> callback) {
        var yaw = cubism$turnedYaw();
        if (yaw != null) callback.setReturnValue(Direction.fromYRot(yaw));
    }

    @Inject(method = "getRotation", at = @At("RETURN"), cancellable = true)
    private void cubism$turnYaw(CallbackInfoReturnable<Float> callback) {
        var yaw = cubism$turnedYaw();
        if (yaw != null) callback.setReturnValue(yaw);
    }

    @Unique
    private PlanetInteraction.Target cubism$hitFrame() {
        var context = (UseOnContext)(Object)this;
        return PlanetInteraction.frameChange(context.getLevel(), hitResult.getBlockPos(), context.getClickedPos());
    }

    @Unique
    private Float cubism$turnedYaw() {
        var context = (UseOnContext)(Object)this;
        var player = context.getPlayer();
        if (player == null) return null;
        var turn = PlanetInteraction.frameChange(context.getLevel(), player.blockPosition(), context.getClickedPos());
        return turn == null ? null : turn.to().yawFrom(turn.from(), turn.direction(player.getViewVector(1.0F)));
    }
}
