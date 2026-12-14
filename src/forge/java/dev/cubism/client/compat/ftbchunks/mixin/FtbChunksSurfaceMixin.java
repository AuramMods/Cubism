package dev.cubism.client.compat.ftbchunks.mixin;

import dev.cubism.client.compat.ftbchunks.PlanetMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets = "art.arcane.auram.map.client.FtbChunksSurface", remap = false)
public abstract class FtbChunksSurfaceMixin {
    @ModifyArgs(method = "fullscreenView", at = @At(value = "INVOKE",
        target = "Lart/arcane/auram/map/client/SurfaceMapRenderer;blocks(Lnet/minecraft/resources/ResourceLocation;IIIIII)Lart/arcane/auram/map/SurfaceMapView;"))
    private static void cubism$requestVisibleFaces(Args blocks) {
        var map = PlanetMap.current();
        if (map == null) return;
        var viewport = new PlanetMap.Bounds(blocks.get(3), blocks.get(4), (int)blocks.get(5) + 1, (int)blocks.get(6) + 1);
        var storage = map.storageView(viewport);
        if (storage == null) return;
        int centerX = blocks.get(1);
        int centerZ = blocks.get(2);
        var focus = map.at(centerX, centerZ);
        blocks.set(1, focus == null ? (storage.left() + storage.right()) / 2 : centerX - focus.shiftX);
        blocks.set(2, focus == null ? (storage.top() + storage.bottom()) / 2 : centerZ - focus.shiftZ);
        blocks.set(3, storage.left());
        blocks.set(4, storage.top());
        blocks.set(5, storage.right() - 1);
        blocks.set(6, storage.bottom() - 1);
    }
}
