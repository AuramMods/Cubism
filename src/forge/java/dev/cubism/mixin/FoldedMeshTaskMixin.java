package dev.cubism.mixin;

import dev.cubism.client.embeddium.FoldedMeshNeighbors;
import me.jellysquid.mods.sodium.client.world.WorldSlice;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class FoldedMeshTaskMixin {
    @Redirect(method = "execute", at = @At(value = "INVOKE",
        target = "Lme/jellysquid/mods/sodium/client/world/WorldSlice;getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cubism$drawOwnedCell(WorldSlice slice, int x, int y, int z) {
        // Only the owner emits geometry. Occlusion and lighting still read the projected neighbor.
        return ((FoldedMeshNeighbors.Slice)(Object)slice).cubism$geometryState(x, y, z);
    }
}
