package dev.cubism.mixin;

import dev.cubism.client.StorageView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelRenderer.class)
public abstract class ParticleSpawnRangeMixin {
    @Shadow private ClientLevel level;

    @Redirect(method = "addParticleInternal(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)Lnet/minecraft/client/particle/Particle;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(DDD)D"))
    private double cubism$spawnDistance(Vec3 eye, double x, double y, double z) {
        var view = StorageView.between(level, Mth.floor(x), Mth.floor(z), eye.x, eye.z);
        return (view == null ? eye : view.cameraInObjectFrame(eye)).distanceToSqr(x, y, z);
    }
}
