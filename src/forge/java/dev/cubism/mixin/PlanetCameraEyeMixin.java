package dev.cubism.mixin;

import dev.cubism.seam.PlanetEyes;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class PlanetCameraEyeMixin {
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
