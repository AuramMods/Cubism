package dev.cubism.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cubism.client.StorageView;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ItemPickupParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(ItemPickupParticle.class)
public abstract class PickupParticleMixin {
    @Shadow @Final private Entity itemEntity;
    @Shadow @Final private Entity target;
    @Shadow private int life;

    @ModifyArgs(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void cubism$drawPickup(Args args, VertexConsumer vertices, Camera camera, float partial) {
        var layout = PlanetLayouts.of(itemEntity.level());
        if (layout == null) return;
        var eye = camera.getPosition();
        var view = layout.region(Mth.floor(eye.x), Mth.floor(eye.z));
        var item = layout.region(itemEntity.getBlockX(), itemEntity.getBlockZ());
        var now = layout.region(target.getBlockX(), target.getBlockZ());
        var previous = layout.region(Mth.floor(target.xOld), Mth.floor(target.zOld));
        if (view == null || item == null || now == null || previous == null
            || (item == view && item == now && item == previous)) return;

        // Both ends of the vanilla flight curve must be in one frame before interpolation.
        var oldPosition = layout.toCube(previous, new Vec3(target.xOld, target.yOld, target.zOld));
        var body = new Vec3(target.getX(), (target.getY() + target.getEyeY()) * 0.5, target.getZ());
        var destination = oldPosition.lerp(layout.toCube(now, body), partial);
        double progress = (life + partial) / 3.0;
        var point = layout.toCube(item, itemEntity.position()).lerp(destination, progress * progress);
        var offset = item.unrotate(point.subtract(layout.toCube(view, eye)));
        args.set(1, offset.x);
        args.set(2, offset.y);
        args.set(3, offset.z);
        if (item != view) args.set(6, new StorageView(layout, view, item).pose(args.get(6)));
    }
}
