package dev.cubism.mixin;

import dev.cubism.client.embeddium.FoldedMeshNeighbors;
import dev.cubism.client.embeddium.RoundedTerrainShade;
import dev.cubism.network.PlanetLayouts;
import me.jellysquid.mods.sodium.client.world.cloned.ChunkRenderContext;
import me.jellysquid.mods.sodium.client.world.cloned.ClonedChunkSectionCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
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
    @Shadow @Final public ClientLevel world;
    @Unique private FoldedMeshNeighbors cubism$neighbors;
    @Unique private final RoundedTerrainShade cubism$shade = new RoundedTerrainShade();

    @Inject(method = "prepare", at = @At("RETURN"))
    private static void cubism$capture(Level level, SectionPos pos, ClonedChunkSectionCache cache,
                                       CallbackInfoReturnable<ChunkRenderContext> cir) {
        var context = cir.getReturnValue();
        if (context != null) {
            var layout = PlanetLayouts.of(level);
            ((FoldedMeshNeighbors.Context)context).cubism$setPlanet(layout, FoldedMeshNeighbors.capture(level, layout, context, cache));
        }
    }

    @Inject(method = "copyData", at = @At("HEAD"))
    private void cubism$install(ChunkRenderContext context, CallbackInfo ci) {
        var folded = (FoldedMeshNeighbors.Context)context;
        cubism$neighbors = folded.cubism$neighbors();
        cubism$shade.install(folded.cubism$layout());
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void cubism$clear(CallbackInfo ci) {
        cubism$neighbors = null;
        cubism$shade.install(null);
    }

    @Override
    public BlockState cubism$geometryState(int x, int y, int z) {
        if (cubism$neighbors != null && cubism$neighbors.owner(x, y, z) != null) {
            cubism$shade.clearBlock();
            return Blocks.AIR.defaultBlockState();
        }
        cubism$shade.setBlock(x, y, z);
        return getBlockState(x, y, z);
    }

    @Override
    public void cubism$clearShadeBlock() {
        cubism$shade.clearBlock();
    }

    @Inject(method = "m_7717_(Lnet/minecraft/core/Direction;Z)F", at = @At("HEAD"), cancellable = true)
    private void cubism$directionalShade(Direction face, boolean shade, CallbackInfoReturnable<Float> cir) {
        if (shade && cubism$shade.applies(world)) {
            cir.setReturnValue(cubism$shade.shade(face.getStepX(), face.getStepY(), face.getStepZ()));
        }
    }

    @Inject(method = "getShade(FFFZ)F", at = @At("HEAD"), cancellable = true)
    private void cubism$normalShade(float x, float y, float z, boolean shade, CallbackInfoReturnable<Float> cir) {
        if (shade && cubism$shade.applies(world)) cir.setReturnValue(cubism$shade.shade(x, y, z));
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
