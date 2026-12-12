package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ReceivingLevelScreen.class)
public abstract class PlanetReceivingLevelMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;isChunkCompiled(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean cubism$landingCompiled(LevelRenderer renderer, BlockPos view) {
        if (!renderer.isChunkCompiled(view)) return false;
        var player = Minecraft.getInstance().player;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null) return true;
        // Embeddium checks eye height, which can be one section above the landing surface.
        var support = player.blockPosition().below();
        return (support.getY() >> 4) == (view.getY() >> 4)
            || player.level().isOutsideBuildHeight(support)
            || support.getY() < layout.firstOwnedY(support.getX(), support.getZ())
            || renderer.isChunkCompiled(support);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/player/LocalPlayer;isSpectator()Z"))
    private boolean cubism$canEnterWithoutTerrain(LocalPlayer player) {
        if (!player.isSpectator()) return false;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null) return true;
        var pos = player.blockPosition();
        // SPACE and unowned columns have no local terrain mesh to wait for.
        return pos.getY() < layout.firstOwnedY(pos.getX(), pos.getZ());
    }
}
