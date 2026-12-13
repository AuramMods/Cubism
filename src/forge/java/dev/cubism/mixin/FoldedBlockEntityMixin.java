package dev.cubism.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.StorageView;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import me.jellysquid.mods.sodium.client.render.viewport.Viewport;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class FoldedBlockEntityMixin {
    @Unique private static final String CULL_PARAMETERS =
        "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/RenderBuffers;"
            + "Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;FLnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"
            + "DDDLnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;)V";

    @Shadow @Final private static boolean ENABLE_BLOCKENTITY_CULLING;
    @Shadow private Viewport currentViewport;
    @Unique private StorageView cubism$cullView;

    @ModifyVariable(method = {"renderBlockEntities" + CULL_PARAMETERS, "renderGlobalBlockEntities" + CULL_PARAMETERS},
        at = @At("STORE"), ordinal = 0)
    private BlockEntity cubism$cullOwner(BlockEntity block) {
        if (ENABLE_BLOCKENTITY_CULLING) {
            var pos = block.getBlockPos();
            var camera = currentViewport.getTransform();
            cubism$cullView = StorageView.between(block.getLevel(), pos.getX(), pos.getZ(), camera.x, camera.z);
        }
        return block;
    }

    // Swinging Lanterns expands the bounds before Embeddium tests them against the viewport.
    @ModifyArg(method = {"renderBlockEntities" + CULL_PARAMETERS, "renderGlobalBlockEntities" + CULL_PARAMETERS},
        at = @At(value = "INVOKE", target =
            "Lme/jellysquid/mods/sodium/client/render/viewport/Viewport;isBoxVisible(Lnet/minecraft/world/phys/AABB;)Z"))
    private AABB cubism$cullBounds(AABB box) {
        var view = cubism$cullView;
        cubism$cullView = null;
        return view == null ? box : view.bounds(box);
    }

    @ModifyArgs(method = "renderBlockEntity", at = @At(value = "INVOKE", target =
        "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V", remap = true))
    private static void cubism$position(Args args, PoseStack pose, RenderBuffers buffers, Long2ObjectMap<?> cracks,
            float partial, MultiBufferSource.BufferSource vertices, double x, double y, double z,
            BlockEntityRenderDispatcher dispatcher, BlockEntity block) {
        var pos = block.getBlockPos();
        var view = StorageView.between(block.getLevel(), pos.getX(), pos.getZ(), x, z);
        if (view == null) return;
        var p = view.inCameraFrame(Vec3.atLowerCornerOf(pos));
        args.set(0, p.x - x);
        args.set(1, p.y - y);
        args.set(2, p.z - z);
    }

    @Inject(method = "renderBlockEntity", at = @At(value = "INVOKE", target =
        "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V", shift = At.Shift.AFTER, remap = true))
    private static void cubism$orientation(PoseStack pose, RenderBuffers buffers, Long2ObjectMap<?> cracks,
            float partial, MultiBufferSource.BufferSource vertices, double x, double y, double z,
            BlockEntityRenderDispatcher dispatcher, BlockEntity block, CallbackInfo ci) {
        var pos = block.getBlockPos();
        var view = StorageView.between(block.getLevel(), pos.getX(), pos.getZ(), x, z);
        if (view != null) view.rotate(pose);
    }
}
