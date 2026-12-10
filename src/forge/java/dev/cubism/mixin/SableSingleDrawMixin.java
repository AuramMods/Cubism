package dev.cubism.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cubism.compat.sable.SubLevelFrame;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.vanilla.SingleBlockSubLevelWrapper;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData", remap = false)
public abstract class SableSingleDrawMixin {
    @Shadow @Final private ClientSubLevel subLevel;

    @Redirect(method = "renderSingleBlock", at = @At(value = "INVOKE", target =
        "Ldev/ryanhcode/sable/sublevel/ClientSubLevel;renderPose()Ldev/ryanhcode/sable/companion/math/Pose3dc;"))
    private Pose3dc cubism$foldDraw(ClientSubLevel body, RenderType layer, VertexConsumer vertices, Matrix4f matrix,
            double x, double y, double z) {
        return SubLevelFrame.viewPose(body.getLevel(), body.renderPose(), x, z);
    }

    @Redirect(method = "renderSingleBlock", at = @At(value = "INVOKE", target =
        "Ldev/ryanhcode/sable/sublevel/render/vanilla/SingleBlockSubLevelWrapper;setup(Lnet/minecraft/client/multiplayer/ClientLevel;DDDLnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void cubism$sampleStoredLight(SingleBlockSubLevelWrapper wrapper, ClientLevel level,
            double x, double y, double z, BlockPos block, BlockState state) {
        // The draw uses the camera's face. The light engine still addresses the body's storage face.
        var position = subLevel.renderPose().position();
        wrapper.setup(level, position.x(), position.y(), position.z(), block, state);
    }
}
