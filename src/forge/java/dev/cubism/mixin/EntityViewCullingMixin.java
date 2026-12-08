package dev.cubism.mixin;

import dev.cubism.client.StorageView;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityViewCullingMixin {
    @ModifyArgs(method = "shouldRender", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/entity/EntityRenderer;shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z"))
    private void cubism$projectObserver(Args args) {
        double x = args.get(2), z = args.get(4);
        net.minecraft.world.entity.Entity entity = args.get(0);
        var view = StorageView.between(entity.level(), entity.getBlockX(), entity.getBlockZ(), x, z);
        if (view == null) return;
        var camera = view.cameraInObjectFrame(new Vec3(x, args.get(3), z));
        args.set(1, view.frustum(args.get(1)));
        args.set(2, camera.x);
        args.set(3, camera.y);
        args.set(4, camera.z);
    }
}
