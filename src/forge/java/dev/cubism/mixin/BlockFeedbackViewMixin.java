package dev.cubism.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cubism.client.StorageView;
import dev.cubism.network.PlanetLayouts;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LevelRenderer.class)
public abstract class BlockFeedbackViewMixin {
    @Shadow private ClientLevel level;

    @Unique private static final String cubism$CRACK_ENTRIES =
        "Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;long2ObjectEntrySet()Lit/unimi/dsi/fastutil/objects/ObjectSet;";

    @Unique private static final String cubism$CRACK_DRAW =
        "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;renderBreakingTexture(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraftforge/client/model/data/ModelData;)V";

    @ModifyArgs(method = "renderHitOutline", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;renderShape(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/phys/shapes/VoxelShape;DDDFFFF)V"))
    private void cubism$positionOutline(Args args, PoseStack pose, VertexConsumer vertices, Entity viewer,
                                       double x, double y, double z, BlockPos pos, BlockState state) {
        var owner = cubism$owner(pos);
        var view = StorageView.between(level, owner.getX(), owner.getZ(), x, z);
        if (view == null) return;

        var folded = new PoseStack();
        folded.last().pose().set(pose.last().pose());
        folded.last().normal().set(pose.last().normal());
        view.placeBlock(folded, owner, new Vec3(x, y, z));
        args.set(0, folded);
        args.set(2, level.getBlockState(owner).getShape(level, owner, CollisionContext.of(viewer)));
        args.set(3, 0.0);
        args.set(4, 0.0);
        args.set(5, 0.0);
    }

    // Local mining can start at an alias. Packets from the server already carry the owning cell.
    @ModifyVariable(method = "destroyBlockProgress", at = @At("HEAD"), argsOnly = true)
    private BlockPos cubism$keepOwner(BlockPos pos) {
        return level == null ? pos : cubism$owner(pos);
    }

    @Redirect(method = "renderLevel", slice = @Slice(from = @At(value = "INVOKE", target = cubism$CRACK_ENTRIES, remap = false),
        to = @At(value = "INVOKE", target = cubism$CRACK_DRAW, remap = false)),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getX()I", ordinal = 0))
    private int cubism$crackRangeX(BlockPos pos, PoseStack pose, float partial, long deadline,
                                  boolean outline, Camera camera) {
        return cubism$shownCorner(pos, camera).getX();
    }

    @Redirect(method = "renderLevel", slice = @Slice(from = @At(value = "INVOKE", target = cubism$CRACK_ENTRIES, remap = false),
        to = @At(value = "INVOKE", target = cubism$CRACK_DRAW, remap = false)),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getY()I", ordinal = 0))
    private int cubism$crackRangeY(BlockPos pos, PoseStack pose, float partial, long deadline,
                                  boolean outline, Camera camera) {
        return cubism$shownCorner(pos, camera).getY();
    }

    @Redirect(method = "renderLevel", slice = @Slice(from = @At(value = "INVOKE", target = cubism$CRACK_ENTRIES, remap = false),
        to = @At(value = "INVOKE", target = cubism$CRACK_DRAW, remap = false)),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getZ()I", ordinal = 0))
    private int cubism$crackRangeZ(BlockPos pos, PoseStack pose, float partial, long deadline,
                                  boolean outline, Camera camera) {
        return cubism$shownCorner(pos, camera).getZ();
    }

    @Inject(method = "renderLevel", slice = @Slice(from = @At(value = "INVOKE", target = cubism$CRACK_ENTRIES, remap = false),
        to = @At(value = "INVOKE", target = cubism$CRACK_DRAW, remap = false)),
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;last()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;"),
        locals = LocalCapture.CAPTURE_FAILHARD)
    private void cubism$positionCrack(PoseStack pose, float partial, long deadline, boolean outline, Camera camera,
            GameRenderer gameRenderer, LightTexture light, Matrix4f projection, CallbackInfo callback,
            ProfilerFiller profiler, Vec3 eye, double x, double y, double z, Matrix4f modelView, boolean capturedFrustum,
            Frustum frustum, float far, boolean skyFog, boolean entityOutlines, MultiBufferSource.BufferSource buffers,
            ObjectIterator<?> progress, Long2ObjectMap.Entry<?> entry, BlockPos pos) {
        var view = StorageView.between(level, pos.getX(), pos.getZ(), eye.x, eye.z);
        if (view == null) return;
        // Keep Sable's translation for plot blocks. Replace the freshly pushed terrain pose before the decal reads it.
        pose.popPose();
        pose.pushPose();
        view.placeBlock(pose, pos, eye);
    }

    @Unique
    private BlockPos cubism$shownCorner(BlockPos pos, Camera camera) {
        var eye = camera.getPosition();
        var view = StorageView.between(level, pos.getX(), pos.getZ(), eye.x, eye.z);
        return view == null ? pos : BlockPos.containing(view.inCameraFrame(Vec3.atLowerCornerOf(pos)));
    }

    @Unique
    private BlockPos cubism$owner(BlockPos pos) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return pos;
        long node = pos.asLong();
        long owner = layout.ownerNode(node);
        return owner == node ? pos : BlockPos.of(owner);
    }

    @Unique
    private boolean cubism$hasPlanetCracks() {
        return level != null && PlanetLayouts.of(level) != null;
    }
}
