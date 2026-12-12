package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class NeighborStateMixin {
    @Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
    private void cubism$notifyOwner(Level level, BlockPos pos, Block block, BlockPos source,
                                         boolean moved, CallbackInfo callback) {
        if (!(level instanceof ServerLevel)) return;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        long node = layout.ownerNode(pos.asLong());
        if (node == pos.asLong()) return;
        callback.cancel();
        var owner = BlockPos.of(node);
        var from = layout.region(pos.getX(), pos.getZ());
        var to = layout.region(owner.getX(), owner.getZ());
        if (to == null) return;
        // A full-chunk ticket can precede the owning strip's actual chunk.
        var chunk = level.getChunkSource().getChunkNow(owner.getX() >> 4, owner.getZ() >> 4);
        if (chunk == null) return;
        var shown = source == null ? null : BlockPos.containing(layout.toStorage(to, layout.toCube(from, Vec3.atCenterOf(source))));
        chunk.getBlockState(owner).neighborChanged(level, owner, block, shown, moved);
    }
}
