package dev.cubism.mixin;

import dev.cubism.client.PlanetLook;
import dev.cubism.client.ShoulderView;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetCrossing;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class PlanetPlayerTurnMixin {
    @Shadow protected abstract boolean isControlledCamera();

    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void cubism$predictPlayerCrossing(CallbackInfo callback) {
        var player = (LocalPlayer)(Object)this;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null || !isControlledCamera()) return;
        PlanetLook.carry(player, layout);
        var turn = PlanetCrossing.playerTurn(layout, player);
        if (turn == null) return;
        // Play packets after this one use the new face, including the regular movement packet below.
        PlanetLayouts.sendPlayerCrossing(player);
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        var from = layout.region(player.getBlockX(), player.getBlockZ());
        turn.apply(true);
        if (ModList.get().isLoaded("shouldersurfing")) {
            var to = layout.region(player.getBlockX(), player.getBlockZ());
            ShoulderView.cross(from, to);
        }
        PlanetLook.shiftHand(player, player.getYRot() - yaw, player.getXRot() - pitch);
    }
}
