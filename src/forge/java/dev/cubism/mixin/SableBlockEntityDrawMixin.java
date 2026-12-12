package dev.cubism.mixin;

import dev.cubism.compat.sable.SubLevelFrame;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.render.dispatcher.VanillaSubLevelRenderDispatcher", remap = false)
public abstract class SableBlockEntityDrawMixin {
    @Redirect(method =
        "renderBlockEntities(Ljava/lang/Iterable;Ldev/ryanhcode/sable/sublevel/render/dispatcher/SubLevelRenderDispatcher$BlockEntityRenderer;DDDFLorg/joml/Matrix4fc;)V",
        at = @At(value = "INVOKE", target =
            "Ldev/ryanhcode/sable/sublevel/ClientSubLevel;renderPose()Ldev/ryanhcode/sable/companion/math/Pose3dc;"))
    private Pose3dc cubism$foldDraw(ClientSubLevel body, Iterable<ClientSubLevel> subLevels,
            SubLevelRenderDispatcher.BlockEntityRenderer renderer, double x, double y, double z,
            float partialTick, Matrix4fc matrix) {
        return SubLevelFrame.viewPose(body.getLevel(), body.renderPose(), x, z);
    }
}
