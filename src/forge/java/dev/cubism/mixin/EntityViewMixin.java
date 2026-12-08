package dev.cubism.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.StorageView;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LevelRenderer.class)
public abstract class EntityViewMixin {
    @ModifyArgs(method = "renderEntity", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void cubism$projectModel(Args args, Entity entity, double x, double y, double z, float partial,
                                     PoseStack pose, MultiBufferSource buffers) {
        var view = StorageView.between(entity.level(), entity.getBlockX(), entity.getBlockZ(), x, z);
        if (view == null) return;
        var camera = view.cameraInObjectFrame(new Vec3(x, y, z));
        args.set(1, args.<Double>get(1) + (x - camera.x));
        args.set(2, args.<Double>get(2) + (y - camera.y));
        args.set(3, args.<Double>get(3) + (z - camera.z));
        args.set(6, view.pose(args.get(6)));
    }
}
