package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.SeamStates;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockCollisions.class)
public abstract class BlockCollisionsMixin {
    @Shadow @Final private CollisionGetter collisionGetter;
    @Unique private boolean cubism$resolved;
    @Unique private @Nullable PlanetLayout cubism$layout;
    @Unique private @Nullable BlockPos cubism$owner;
    @Unique private Face cubism$from;
    @Unique private Face cubism$to;

    @Redirect(method = "computeNext", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/BlockGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cubism$readOwner(BlockGetter chunk, BlockPos pos) {
        if (!cubism$resolved) {
            cubism$layout = collisionGetter instanceof Level level ? PlanetLayouts.of(level) : null;
            cubism$resolved = true;
        }
        cubism$owner = null;
        var layout = cubism$layout;
        if (layout == null || pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ())) return chunk.getBlockState(pos);
        var to = layout.region(pos.getX(), pos.getZ());
        if (to == null || to == Face.SPACE && !chunk.getBlockState(pos).isAir()) return chunk.getBlockState(pos);
        var owner = layout.ownerStorage(to, pos);
        var from = layout.region(owner.getX(), owner.getZ());
        if (from == null || from == Face.SPACE || from == to) return chunk.getBlockState(pos);
        var level = (Level)collisionGetter;
        if (level.isOutsideBuildHeight(owner)) return chunk.getBlockState(pos);
        var source = level.getChunkSource().getChunkNow(owner.getX() >> 4, owner.getZ() >> 4);
        if (source == null) return chunk.getBlockState(pos);
        cubism$owner = owner;
        cubism$from = from;
        cubism$to = to;
        return source.getBlockState(owner);
    }

    @Redirect(method = "computeNext", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape cubism$turnShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (cubism$owner == null) return state.getCollisionShape(level, pos, context);
        return SeamStates.rotateShape(state.getCollisionShape(level, cubism$owner, context), cubism$from, cubism$to);
    }
}
