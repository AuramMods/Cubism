package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetCrossing;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class PlanetWalkingMixin {
    @Shadow protected abstract boolean isControlledCamera();

    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void cubism$predictWalkingCrossing(CallbackInfo callback) {
        var player = (LocalPlayer)(Object)this;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null || !isControlledCamera()) return;
        var turn = PlanetCrossing.walkingTurn(layout, player);
        if (turn == null) return;
        // Play packets after this one use the new face, including the regular movement packet below.
        PlanetLayouts.sendWalkingCrossing(player);
        turn.apply(true);
    }
}
