package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PistonStructureResolver.class)
public abstract class PistonStructureResolverMixin {
    @Redirect(method = {"resolve", "addBlockLine", "addBranchingBlocks"}, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cubism$readLine(Level level, BlockPos pos) {
        var layout = PlanetLayouts.of(level);
        long node = pos.asLong();
        long ownerNode = layout == null ? node : layout.ownerNode(node);
        if (ownerNode == node) return level.getBlockState(pos);
        var owner = BlockPos.of(ownerNode);
        // A missing section or a shape that appears as air must still stop the piston.
        var chunk = level.getChunkSource().getChunkNow(owner.getX() >> 4, owner.getZ() >> 4);
        if (chunk == null || level.isOutsideBuildHeight(owner)) return Blocks.OBSIDIAN.defaultBlockState();
        var state = chunk.getBlockState(owner);
        if (state.isAir()) return state;
        var view = level.getBlockState(pos);
        return view.isAir() || state.getPistonPushReaction() == PushReaction.DESTROY ? Blocks.OBSIDIAN.defaultBlockState() : view;
    }

    @Redirect(method = {"resolve", "addBlockLine"}, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/piston/PistonBaseBlock;isPushable(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;ZLnet/minecraft/core/Direction;)Z"))
    private boolean cubism$canPlace(BlockState state, Level level, BlockPos pos, Direction push,
                                   boolean destroy, Direction connection) {
        if (!PistonBaseBlock.isPushable(state, level, pos, push, destroy, connection)) return false;
        var layout = PlanetLayouts.of(level);
        if (layout == null || state.isAir() || destroy && state.getPistonPushReaction() == PushReaction.DESTROY) return true;
        var destination = pos.relative(push);
        long ownerNode = layout.ownerNode(destination.asLong());
        if (ownerNode == destination.asLong()) return true;
        var owner = BlockPos.of(ownerNode);
        var from = layout.region(destination.getX(), destination.getZ());
        var to = layout.region(owner.getX(), owner.getZ());
        return to != null && !level.isOutsideBuildHeight(owner) && level.hasChunkAt(owner)
            && !SeamStates.turn(state, from, to).isAir();
    }
}
