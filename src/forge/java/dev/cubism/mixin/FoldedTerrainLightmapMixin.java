package dev.cubism.mixin;

import dev.cubism.client.PlanetLightmaps;
import me.jellysquid.mods.sodium.client.util.TextureUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderInterface", remap = false)
public abstract class FoldedTerrainLightmapMixin {
    @Redirect(method = "setupState", at = @At(value = "INVOKE",
        target = "Lme/jellysquid/mods/sodium/client/util/TextureUtil;getLightTextureId()I"))
    private int cubism$faceTexture() {
        return PlanetLightmaps.terrainTexture(TextureUtil.getLightTextureId());
    }
}
