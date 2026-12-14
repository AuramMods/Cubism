package dev.cubism.client.compat.ftbchunks.mixin;

import dev.cubism.client.compat.ftbchunks.PlanetMap;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "art.arcane.auram.map.client.FullscreenMapTransform", remap = false)
public abstract class FullscreenMapTransformMixin implements PlanetMap.ClaimView {
    @Shadow @Final private double minBlockX, minBlockZ, pixelsPerBlock;
    @Shadow public abstract int chunkEdgeX(int chunk);
    @Shadow public abstract int chunkEdgeY(int chunk);

    @Inject(method = "chunkAt", at = @At("RETURN"), cancellable = true)
    private void cubism$pickClaim(double mouseX, double mouseY, CallbackInfoReturnable<ChunkPos> cir) {
        var map = PlanetMap.current();
        if (map == null) return;
        int mapX = Mth.floor(minBlockX + (Math.floor(mouseX) + 0.5) / pixelsPerBlock);
        int mapZ = Mth.floor(minBlockZ + (Math.floor(mouseY) + 0.5) / pixelsPerBlock);
        var panel = map.at(mapX, mapZ);
        var chunk = cir.getReturnValue();
        cir.setReturnValue(panel == null ? null : new ChunkPos(chunk.x - panel.shiftX / 16, chunk.z - panel.shiftZ / 16));
    }

    @Override
    public int cubism$edge(int chunkX, int chunkZ, int edge, boolean horizontal) {
        var map = PlanetMap.current();
        if (map == null) return horizontal ? chunkEdgeX(edge) : chunkEdgeY(edge);
        var panel = map.forStorage(chunkX * 16 + 8, chunkZ * 16 + 8);
        if (panel == null) return 0;
        var bounds = panel.bounds;
        int clipped = horizontal ? Mth.clamp(edge * 16 + panel.shiftX, bounds.left(), bounds.right())
            : Mth.clamp(edge * 16 + panel.shiftZ, bounds.top(), bounds.bottom());
        return (int)Math.round((clipped - (horizontal ? minBlockX : minBlockZ)) * pixelsPerBlock);
    }
}
