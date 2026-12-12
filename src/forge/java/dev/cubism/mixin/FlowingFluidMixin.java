package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
    @Shadow protected abstract int getDropOff(LevelReader level);
    @Shadow protected abstract FluidState getNewLiquid(Level level, BlockPos pos, BlockState state);
    @Shadow protected abstract void spreadTo(LevelAccessor level, BlockPos pos, BlockState state, Direction direction, FluidState target);
    @Shadow private boolean canPassThroughWall(Direction direction, BlockGetter level, BlockPos pos, BlockState state,
                                               BlockPos next, BlockState nextState) {
        throw new AssertionError();
    }

    @Shadow private void spreadToSides(Level level, BlockPos pos, FluidState fluid, BlockState state) {
        throw new AssertionError();
    }
    @Shadow protected abstract boolean canSpreadTo(BlockGetter level, BlockPos from, BlockState state, Direction direction,
                                                   BlockPos next, BlockState nextState, FluidState existing, Fluid incoming);
    @Shadow private boolean canPassThrough(BlockGetter level, Fluid fluid, BlockPos from, BlockState state,
                                           Direction direction, BlockPos next, BlockState nextState, FluidState existing) {
        throw new AssertionError();
    }

    @Inject(method = "spread", at = @At("HEAD"), cancellable = true)
    private void cubism$spreadOnDiagonal(Level level, BlockPos pos, FluidState fluid, CallbackInfo callback) {
        var layout = PlanetLayouts.of(level);
        if (!(level instanceof ServerLevel server) || layout == null || fluid.isEmpty()) return;
        int floor = layout.firstOwnedY(pos.getX(), pos.getZ());
        if (floor == Integer.MAX_VALUE || pos.getY() > floor + 1) return;
        if (pos.getY() < floor) {
            callback.cancel();
            return;
        }
        for (Direction direction : Direction.values()) {
            var adjacent = pos.relative(direction);
            long node = layout.ownerNode(adjacent.asLong());
            if (node == adjacent.asLong()) continue;
            long column = ChunkPos.asLong(BlockPos.of(node));
            // Use the same loaded-entity and ticking-chunk conditions as the server fluid tick queue.
            if (!server.areEntitiesLoaded(column) || !server.getChunkSource().isPositionTicking(column)) {
                level.scheduleTick(pos, fluid.getType(), 20);
                callback.cancel();
                return;
            }
        }
        var below = pos.below();
        var owner = BlockPos.of(layout.ownerNode(below.asLong()));
        if (owner.getY() != pos.getY()) return;

        // Crossing this diagonal spends one fluid level, just like the sideways outlets on this face.
        var state = level.getBlockState(pos);
        spreadToSides(level, pos, fluid, state);
        var belowState = level.getBlockState(below);
        if (canSpreadTo(level, pos, state, Direction.DOWN, below, belowState, belowState.getFluidState(), fluid.getType()))
            cubism$pourIntoOwner(layout, level, below, owner, Direction.DOWN);
        callback.cancel();
    }

    @Inject(method = "isWaterHole", at = @At("HEAD"), cancellable = true)
    private void cubism$holeAltitude(BlockGetter access, Fluid fluid, BlockPos pos, BlockState state, BlockPos below,
                                     BlockState belowState, CallbackInfoReturnable<Boolean> result) {
        var layout = access instanceof Level level ? PlanetLayouts.of(level) : null;
        if (layout != null && BlockPos.getY(layout.ownerNode(below.asLong())) >= BlockPos.getY(layout.ownerNode(pos.asLong())))
            result.setReturnValue(false);
    }

    @Redirect(method = {"getSpread", "getSlopeDistance"}, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/material/FlowingFluid;canPassThrough(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)Z"))
    private boolean cubism$levelOutlet(FlowingFluid self, BlockGetter access, Fluid fluid, BlockPos from, BlockState state,
                                       Direction direction, BlockPos next, BlockState nextState, FluidState existing) {
        var layout = access instanceof Level level ? PlanetLayouts.of(level) : null;
        return (layout == null || BlockPos.getY(layout.ownerNode(from.asLong())) == BlockPos.getY(layout.ownerNode(next.asLong())))
            && canPassThrough(access, fluid, from, state, direction, next, nextState, existing);
    }

    @Inject(method = "getNewLiquid", at = @At("RETURN"), cancellable = true)
    private void cubism$seamInflow(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<FluidState> result) {
        var layout = PlanetLayouts.of(level);
        if (layout == null || pos.getY() != layout.firstOwnedY(pos.getX(), pos.getZ())) return;
        var fluid = result.getReturnValue();
        if (fluid.isSource() || fluid.getAmount() == 8) return;
        var self = (FlowingFluid)(Object)this;
        int amount = fluid.getAmount();
        for (Direction direction : Direction.values()) {
            var neighbor = pos.relative(direction);
            long ownerNode = layout.ownerNode(neighbor.asLong());
            if (ownerNode == neighbor.asLong()) continue;
            var owner = BlockPos.of(ownerNode);
            if (owner.getY() < pos.getY()) continue;
            // Fluid ticks can run while the adjacent strip still has a pending full chunk.
            var chunk = level.getChunkSource().getChunkNow(owner.getX() >> 4, owner.getZ() >> 4);
            if (chunk == null) continue;
            var other = chunk.getFluidState(owner);
            if (!other.getType().isSame(self) || !canPassThroughWall(direction, level, pos, state, neighbor, level.getBlockState(neighbor))) continue;
            if (owner.getY() > pos.getY()) {
                result.setReturnValue(self.getFlowing(8, true));
                return;
            }
            // The cell below the diagonal can be alongside the source on the other face.
            if (direction == Direction.DOWN) amount = Math.max(amount, other.getAmount() - getDropOff(level));
        }
        if (amount > fluid.getAmount()) result.setReturnValue(self.getFlowing(amount, false));
    }

    @Redirect(method = {"spread", "spreadToSides"}, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/material/FlowingFluid;spreadTo(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/material/FluidState;)V"))
    private void cubism$pour(FlowingFluid self, LevelAccessor access, BlockPos pos, BlockState state,
                             Direction direction, FluidState target) {
        var layout = access instanceof Level level ? PlanetLayouts.of(level) : null;
        long node = pos.asLong();
        long ownerNode = layout == null ? node : layout.ownerNode(node);
        if (ownerNode == node) {
            spreadTo(access, pos, state, direction, target);
            return;
        }
        cubism$pourIntoOwner(layout, (Level)access, pos, BlockPos.of(ownerNode), direction);
    }

    @Unique
    private void cubism$pourIntoOwner(PlanetLayout layout, Level level, BlockPos pos, BlockPos owner, Direction direction) {
        var from = layout.region(pos.getX(), pos.getZ());
        var to = layout.region(owner.getX(), owner.getZ());
        if (to == null || owner.getY() > pos.relative(direction.getOpposite()).getY()) return;
        var chunk = level.getChunkSource().getChunkNow(owner.getX() >> 4, owner.getZ() >> 4);
        if (chunk == null) return;
        var ownerState = chunk.getBlockState(owner);
        var liquid = getNewLiquid(level, owner, ownerState);
        if (!liquid.isEmpty() && !liquid.equals(ownerState.getFluidState()))
            spreadTo(level, owner, ownerState, SeamStates.rotate(from, to, direction), liquid);
    }
}
