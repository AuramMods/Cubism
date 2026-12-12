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
        Vec3 vanilla = new Vec3(args.get(0), args.get(1), args.get(2));
        var eye = PlanetEyes.position(player, vanilla, vanilla.y - player.getPosition(partial).y);
        if (eye != vanilla) args.setAll(eye.x, eye.y, eye.z);
    }
}
