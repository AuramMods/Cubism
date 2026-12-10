package dev.cubism.mixin;

import dev.cubism.client.embeddium.FoldedMeshNeighbors;
import me.jellysquid.mods.sodium.client.world.cloned.ChunkRenderContext;
import me.jellysquid.mods.sodium.client.world.cloned.ClonedChunkSectionCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.world.WorldSlice", remap = false)
public abstract class FoldedWorldSliceMixin implements FoldedMeshNeighbors.Slice {
    @Shadow public abstract BlockState getBlockState(int x, int y, int z);
    @Unique private FoldedMeshNeighbors cubism$neighbors;

    @Inject(method = "prepare", at = @At("RETURN"))
    private static void cubism$capture(Level level, SectionPos pos, ClonedChunkSectionCache cache,
                                       CallbackInfoReturnable<ChunkRenderContext> cir) {
        var context = cir.getReturnValue();
        if (context != null) {
            ((FoldedMeshNeighbors.Context)context).cubism$setNeighbors(FoldedMeshNeighbors.capture(level, context, cache));
        }
    }

    @Inject(method = "copyData", at = @At("HEAD"))
    private void cubism$install(ChunkRenderContext context, CallbackInfo ci) {
        cubism$neighbors = ((FoldedMeshNeighbors.Context)context).cubism$neighbors();
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void cubism$clear(CallbackInfo ci) {
        cubism$neighbors = null;
    }

    @Override
    public BlockState cubism$geometryState(int x, int y, int z) {
        if (cubism$neighbors != null && cubism$neighbors.owner(x, y, z) != null) return Blocks.AIR.defaultBlockState();
        return getBlockState(x, y, z);
    }

    @Inject(method = "getBlockState(III)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("HEAD"), cancellable = true)
    private void cubism$block(int x, int y, int z, CallbackInfoReturnable<BlockState> cir) {
        if (cubism$neighbors == null) return;
        var owner = cubism$neighbors.owner(x, y, z);
        if (owner != null) cir.setReturnValue(cubism$neighbors.block((BlockGetter)(Object)this, owner, x, y, z));
    }

    @Inject(method = "m_45517_(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/BlockPos;)I",
        at = @At("HEAD"), cancellable = true)
    private void cubism$light(LightLayer layer, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (cubism$neighbors == null) return;
        var owner = cubism$neighbors.owner(pos.getX(), pos.getY(), pos.getZ());
        if (owner != null) cir.setReturnValue(cubism$neighbors.light(owner, layer));
    }

    @Inject(method = "m_45524_(Lnet/minecraft/core/BlockPos;I)I", at = @At("HEAD"), cancellable = true)
    private void cubism$rawLight(BlockPos pos, int darkness, CallbackInfoReturnable<Integer> cir) {
        if (cubism$neighbors == null) return;
        var owner = cubism$neighbors.owner(pos.getX(), pos.getY(), pos.getZ());
        if (owner != null) {
            cir.setReturnValue(Math.max(cubism$neighbors.light(owner, LightLayer.SKY) - darkness,
                cubism$neighbors.light(owner, LightLayer.BLOCK)));
        }
    }
}
