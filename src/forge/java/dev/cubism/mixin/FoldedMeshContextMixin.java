package dev.cubism.mixin;

import dev.cubism.client.embeddium.FoldedMeshNeighbors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.world.cloned.ChunkRenderContext", remap = false)
public abstract class FoldedMeshContextMixin implements FoldedMeshNeighbors.Context {
    @Unique private FoldedMeshNeighbors cubism$neighbors;

    @Override
    public FoldedMeshNeighbors cubism$neighbors() {
        return cubism$neighbors;
    }

    @Override
    public void cubism$setNeighbors(FoldedMeshNeighbors neighbors) {
        cubism$neighbors = neighbors;
    }
}
