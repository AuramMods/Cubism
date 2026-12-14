package dev.cubism.client.compat.ftbchunks.mixin;

import dev.cubism.client.compat.ftbchunks.PlanetMap;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "art.arcane.auram.map.client.FullscreenChunkClaims", remap = false)
public abstract class FullscreenChunkClaimsMixin {
    @Redirect(method = "drawTile", at = @At(value = "INVOKE",
        target = "Lart/arcane/auram/map/client/FullscreenMapTransform;chunkEdgeX(I)I"))
    private static int cubism$claimColumn(@Coerce Object transform, int edge, GuiGraphics graphics, @Coerce Object view,
            int chunkX, int chunkZ, int width, int height, int top, @Coerce Object claim, UUID owner, boolean hovered) {
        return ((PlanetMap.ClaimView)transform).cubism$edge(chunkX, chunkZ, edge, true);
    }

    @Redirect(method = "drawTile", at = @At(value = "INVOKE",
        target = "Lart/arcane/auram/map/client/FullscreenMapTransform;chunkEdgeY(I)I"))
    private static int cubism$claimRow(@Coerce Object transform, int edge, GuiGraphics graphics, @Coerce Object view,
            int chunkX, int chunkZ, int width, int height, int top, @Coerce Object claim, UUID owner, boolean hovered) {
        return ((PlanetMap.ClaimView)transform).cubism$edge(chunkX, chunkZ, edge, false);
    }
}
