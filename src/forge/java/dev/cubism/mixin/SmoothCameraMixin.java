package dev.cubism.mixin;

import com.yoima.smooththirdpersoncamera.config.SmoothThirdPersonCameraConfig;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetEyes;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.yoima.smooththirdpersoncamera.camera.ThirdPersonCameraSmoother", remap = false)
public abstract class SmoothCameraMixin {
    @Shadow @Final private SmoothThirdPersonCameraConfig config;
    @Shadow private boolean hasCameraPos;
    @Shadow private double cameraX;
    @Shadow private double cameraY;
    @Shadow private double cameraZ;
    @Unique private ResourceKey<Level> cubism$dimension;

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void cubism$follow(Minecraft client, double x, double y, double z, CallbackInfo callback) {
        var player = client.player;
        var layout = player == null || player != client.getCameraEntity() ? null : PlanetLayouts.of(player.level());
        if (layout == null) {
            if (cubism$dimension != null) hasCameraPos = false;
            cubism$dimension = null;
            return;
        }
        // Smooth F5 discards Camera.setup's interpolated eye and normally follows the last tick's feet.
        var feet = player.getPosition(client.getFrameTime());
        double height = player.getEyeHeight();
        Vec3 eye = PlanetEyes.position(player, feet.add(0, height, 0), height);
        var dimension = player.level().dimension();
        if (hasCameraPos && dimension == cubism$dimension) {
            var face = layout.region(player.getBlockX(), player.getBlockZ());
            var previous = layout.inFrame(face, new Vec3(cameraX, cameraY, cameraZ));
            double distance = previous.distanceTo(feet);
            if (distance <= config.maxDistance && config.maxDistance > 0) {
                // Retain the mod's distance response at 60 Hz, scaled to elapsed frame time in ticks.
                double rate = config.smoothness * (1 - Math.exp(-distance / config.maxDistance));
                double factor = 1 - Math.pow(1 - Mth.clamp(rate, 0, 1), client.getDeltaFrameTime() * 3);
                eye = previous.lerp(eye, factor);
            }
        }
        cubism$dimension = dimension;
        hasCameraPos = true;
        cameraX = eye.x;
        cameraY = eye.y;
        cameraZ = eye.z;
        callback.cancel();
    }
}
