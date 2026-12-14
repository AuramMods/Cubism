package dev.cubism.mixin;

import dev.cubism.client.PlanetLook;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetEyes;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class PlanetCameraEyeMixin {
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Unique private boolean cubism$rolled;

    @Inject(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D"))
    private void cubism$beforeZoom(BlockGetter level, Entity entity, boolean detached, boolean flipped, float partial, CallbackInfo callback) {
        cubism$frame(entity, partial, true);
    }

    @Inject(method = "setup", at = @At("RETURN"))
    private void cubism$finish(BlockGetter level, Entity entity, boolean detached, boolean flipped, float partial, CallbackInfo callback) {
        if (!detached) cubism$frame(entity, partial, false);
        if (cubism$rolled) {
            // Restore the original basis, including any sway added during zoom. Forge applies roll on the pose stack.
            var camera = (Camera)(Object)this;
            camera.getLeftVector().set(1, 0, 0).rotate(camera.rotation());
            camera.getUpVector().set(0, 1, 0).rotate(camera.rotation());
            cubism$rolled = false;
        }
    }

    @Unique
    private void cubism$frame(Entity entity, float partial, boolean detached) {
        if (!(entity instanceof LocalPlayer player) || player.isSleeping() || player.isPassenger()) return;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null) return;
        var camera = (Camera)(Object)this;
        var face = layout.region(player.getBlockX(), player.getBlockZ());
        if (face == null || face == Face.SPACE) return;
        var up = PlanetLook.frameUp(player, layout, partial);
        var look = PlanetLook.frameLook(player, layout, camera, up);
        if (look != null) setRotation(PlanetLook.yaw(look, camera.getYRot()), PlanetLook.pitch(look));
        if (!detached) return;
        // The shoulder offset and its collision ray use these vectors before Forge's roll event.
        float angle = PlanetLook.roll(camera, up);
        if (angle == 0) return;
        var forward = camera.getLookVector();
        camera.getLeftVector().rotateAxis(angle, forward.x, forward.y, forward.z);
        camera.getUpVector().rotateAxis(angle, forward.x, forward.y, forward.z);
        cubism$rolled = true;
    }

    @ModifyArgs(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V"))
    private void cubism$eye(Args args, BlockGetter level, Entity entity, boolean detached, boolean flipped, float partial) {
        if (!(entity instanceof Player player)) return;
        // A redirected call can expose the Camera receiver as its first argument.
        int x = args.get(0) instanceof Camera ? 1 : 0;
        Vec3 vanilla = new Vec3(args.get(x), args.get(x + 1), args.get(x + 2));
        var eye = PlanetEyes.position(player, vanilla, vanilla.y - player.getPosition(partial).y);
        if (eye != vanilla) {
            args.set(x, eye.x);
            args.set(x + 1, eye.y);
            args.set(x + 2, eye.z);
        }
    }
}
