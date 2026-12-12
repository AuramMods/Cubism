package dev.cubism.mixin;

import dev.cubism.compat.sable.SubLevelFrame;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.ClientSubLevel", remap = false)
public abstract class SableRenderPoseMixin {
    @Shadow @Final private Pose3d renderPose;

    @Inject(method = "renderPose(F)Ldev/ryanhcode/sable/companion/math/Pose3dc;", at = @At(value = "INVOKE", target =
        "Ldev/ryanhcode/sable/sublevel/ClientSubLevel;logicalPose()Ldev/ryanhcode/sable/companion/math/Pose3d;"),
        cancellable = true)
    private void cubism$blendFold(float partialTick, CallbackInfoReturnable<Pose3dc> cir) {
        var body = (ClientSubLevel)(Object)this;
        // Sable has already cached this partial tick and copied its previous pose into the result.
        if (SubLevelFrame.interpolateAcrossFold(body.getLevel(), renderPose, body.logicalPose(), partialTick, renderPose)) {
            cir.setReturnValue(renderPose);
        }
    }
}
