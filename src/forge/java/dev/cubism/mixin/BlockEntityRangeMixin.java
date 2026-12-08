package dev.cubism.mixin;

import dev.cubism.client.StorageView;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRangeMixin {
    @ModifyArgs(method = "render", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/phys/Vec3;)Z"))
    private void cubism$localObserver(Args args) {
        BlockEntity block = args.get(0);
        Vec3 camera = args.get(1);
        var pos = block.getBlockPos();
        var view = StorageView.between(block.getLevel(), pos.getX(), pos.getZ(), camera.x, camera.z);
        if (view != null) args.set(1, view.cameraInObjectFrame(camera));
    }
}
