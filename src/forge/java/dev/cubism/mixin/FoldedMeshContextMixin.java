package dev.cubism.mixin;

import dev.cubism.client.embeddium.FoldedMeshNeighbors;
import dev.cubism.cube.PlanetLayout;
import javax.annotation.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.world.cloned.ChunkRenderContext", remap = false)
public abstract class FoldedMeshContextMixin implements FoldedMeshNeighbors.Context {
    @Unique private @Nullable PlanetLayout cubism$layout;
    @Unique private @Nullable FoldedMeshNeighbors cubism$neighbors;

    @Override
    public @Nullable PlanetLayout cubism$layout() {
        return cubism$layout;
    }

    @Override
    public FoldedMeshNeighbors cubism$neighbors() {
        return cubism$neighbors;
    }

    @Override
    public void cubism$setPlanet(@Nullable PlanetLayout layout, @Nullable FoldedMeshNeighbors neighbors) {
        cubism$layout = layout;
        cubism$neighbors = neighbors;
    }
}
