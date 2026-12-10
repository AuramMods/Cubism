package dev.cubism.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cubism.compat.sable.SubLevelFrame;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData", remap = false)
public abstract class SableSingleDrawMixin {
    @Redirect(method = "renderSingleBlock", at = @At(value = "INVOKE", target =
        "Ldev/ryanhcode/sable/sublevel/ClientSubLevel;renderPose()Ldev/ryanhcode/sable/companion/math/Pose3dc;"))
    private Pose3dc cubism$foldDraw(ClientSubLevel body, RenderType layer, VertexConsumer vertices, Matrix4f matrix,
            double x, double y, double z) {
        return SubLevelFrame.viewPose(body.getLevel(), body.renderPose(), x, z);
    }
}
