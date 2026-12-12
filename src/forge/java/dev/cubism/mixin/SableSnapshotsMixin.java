package dev.cubism.mixin;

import dev.cubism.compat.sable.SubLevelFrame;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.network.client.SubLevelSnapshotInterpolator", remap = false)
public abstract class SableSnapshotsMixin {
    @Redirect(method = "getSampleAt", at = @At(value = "INVOKE", target =
        "Ldev/ryanhcode/sable/companion/math/Pose3dc;lerp(Ldev/ryanhcode/sable/companion/math/Pose3dc;DLdev/ryanhcode/sable/companion/math/Pose3d;)Ldev/ryanhcode/sable/companion/math/Pose3d;"))
    private Pose3d cubism$interpolate(Pose3dc previous, Pose3dc next, double amount, Pose3d output) {
        return SubLevelFrame.interpolate(Minecraft.getInstance().level, previous, next, amount, output);
    }

    @Redirect(method = "getSampleAt", at = @At(value = "INVOKE", target =
        "Ldev/ryanhcode/sable/companion/math/Pose3d;lerp(Ldev/ryanhcode/sable/companion/math/Pose3dc;D)Ldev/ryanhcode/sable/companion/math/Pose3d;"))
    private Pose3d cubism$extrapolate(Pose3d previous, Pose3dc next, double amount) {
        return SubLevelFrame.interpolate(Minecraft.getInstance().level, previous, next, amount, previous);
    }
}
