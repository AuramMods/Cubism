package dev.cubism.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cubism.client.BillboardView;
import dev.cubism.client.StorageView;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ParticleEngine.class)
public abstract class ParticleBoundsMixin {
    @Redirect(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
        remap = false, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;getBoundingBox()Lnet/minecraft/world/phys/AABB;", remap = true))
    private AABB cubism$bounds(Particle particle, PoseStack pose, MultiBufferSource.BufferSource buffer,
                                   LightTexture light, Camera camera, float partial, Frustum original) {
        var box = particle.getBoundingBox();
        var eye = camera.getPosition();
        var view = StorageView.between(camera.getEntity().level(), Mth.floor((box.minX + box.maxX) * .5),
            Mth.floor((box.minZ + box.maxZ) * .5), eye.x, eye.z);
        return view == null ? box : view.bounds(box);
    }

    @Redirect(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
        remap = false, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;render(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/Camera;F)V", remap = true))
    private void cubism$draw(Particle particle, VertexConsumer vertices, Camera camera, float partial) {
        var eye = camera.getPosition();
        var origin = particle instanceof BillboardView sprite ? sprite.cubism$renderOrigin(eye, partial) : eye;
        if (origin == eye) {
            particle.render(vertices, camera, partial);
            return;
        }
        var access = (ParticleCameraAccessor)camera;
        access.cubism$setRenderPosition(origin);
        try {
            particle.render(vertices, camera, partial);
        } finally {
            access.cubism$setRenderPosition(eye);
        }
    }
}
