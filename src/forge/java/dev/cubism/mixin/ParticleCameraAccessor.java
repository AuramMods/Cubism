package dev.cubism.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface ParticleCameraAccessor {
    @Invoker("setPosition")
    void cubism$setRenderPosition(Vec3 position);
}
