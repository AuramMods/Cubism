package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.SeamStates;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelSeamMixin implements SignalGetter {
    @Unique
    private static @Nullable BlockPos cubism$owner(PlanetLayout layout, BlockPos pos) {
        if (layout == null || pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ())) return null;
        Face from = layout.region(pos.getX(), pos.getZ());
        if (from == null || from == Face.SPACE) return null;
        BlockPos owner = layout.ownerStorage(from, pos);
        return owner.equals(pos) ? null : owner;
    }

    @Unique
    private @Nullable BlockPos cubism$loadedSignalOwner(PlanetLayout layout, BlockPos pos) {
        var owner = cubism$owner(layout, pos);
        return owner != null && cubism$availableChunk((Level)(Object)this, owner) != null ? owner : null;
    }

    @Unique
    private static @Nullable LevelChunk cubism$availableChunk(Level level, BlockPos pos) {
        return level.isOutsideBuildHeight(pos) ? null
            : level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Unique
    private static Direction cubism$signalSide(PlanetLayout layout, BlockPos pos, BlockPos owner, Direction side) {
        return SeamStates.rotate(layout.region(pos.getX(), pos.getZ()), layout.region(owner.getX(), owner.getZ()), side);
    }

    // A diode can emit across a fold even when its horizontal facing has no turned block state.
    @Override
    public int getSignal(BlockPos pos, Direction side) {
        var layout = PlanetLayouts.of((Level)(Object)this);
        var owner = cubism$loadedSignalOwner(layout, pos);
        if (owner != null) {
            side = cubism$signalSide(layout, pos, owner, side);
            pos = owner;
        }
        // Preserve Forge's state-dependent weak-power hook in the receiving frame.
        var state = getBlockState(pos);
        int signal = state.getSignal(this, pos, side);
        return state.shouldCheckWeakPower(this, pos, side) ? Math.max(signal, getDirectSignalTo(pos)) : signal;
    }

    @Override
    public int getDirectSignal(BlockPos pos, Direction side) {
        var layout = PlanetLayouts.of((Level)(Object)this);
        var owner = cubism$loadedSignalOwner(layout, pos);
        if (owner != null) {
            side = cubism$signalSide(layout, pos, owner, side);
            pos = owner;
        }
        return getBlockState(pos).getDirectSignal(this, pos, side);
    }

    @Override
    public int getControlInputSignal(BlockPos pos, Direction side, boolean onlyDiodes) {
        var layout = PlanetLayouts.of((Level)(Object)this);
        var owner = cubism$loadedSignalOwner(layout, pos);
        if (owner != null) {
            side = cubism$signalSide(layout, pos, owner, side);
            pos = owner;
        }
        var state = getBlockState(pos);
        if (onlyDiodes) return DiodeBlock.isDiode(state) ? getDirectSignal(pos, side) : 0;
        if (state.is(Blocks.REDSTONE_BLOCK)) return 15;
        if (state.is(Blocks.REDSTONE_WIRE)) return state.getValue(RedStoneWireBlock.POWER);
        return state.isSignalSource() ? getDirectSignal(pos, side) : 0;
    }

    @Inject(method = "neighborShapeChanged", at = @At("HEAD"), cancellable = true)
    private void cubism$queueShapeOnOwner(Direction direction, BlockState neighbor, BlockPos pos, BlockPos neighborPos,
                                          int flags, int limit, CallbackInfo callback) {
        Level level = (Level)(Object)this;
        if (level.isClientSide) return;
        var layout = PlanetLayouts.of(level);
        var owner = cubism$owner(layout, pos);
        if (owner == null) return;
        callback.cancel();
        var from = layout.region(pos.getX(), pos.getZ());
        var to = layout.region(owner.getX(), owner.getZ());
        // The queued shape update reads the owning state. A ticket alone does not make that state available.
        if (to == null || cubism$availableChunk(level, owner) == null) return;
        var side = SeamStates.rotate(from, to, direction);
        var shown = BlockPos.containing(layout.toStorage(to, layout.toCube(from, Vec3.atCenterOf(neighborPos))));
        level.neighborShapeChanged(side, SeamStates.turn(neighbor, from, to), owner, shown, flags, limit);
    }

    @Inject(method = "updateNeighbourForOutputSignal", at = @At("HEAD"), cancellable = true)
    private void cubism$notifyAnalogNeighbors(BlockPos pos, Block block, CallbackInfo callback) {
        Level level = (Level)(Object)this;
        var layout = PlanetLayouts.of(level);
        if (layout == null || pos.getY() > layout.firstOwnedY(pos.getX(), pos.getZ()) + 2L) return;
        var from = layout.region(pos.getX(), pos.getZ());
        if (from == null || from == Face.SPACE) return;

        // Forge checks the neighbor's local height and schedules its tick at the supplied position.
        var source = layout.toCube(from, Vec3.atCenterOf(pos));
        for (Direction direction : Direction.values()) {
            for (int distance = 1; distance <= 2; distance++) {
                var target = layout.ownerStorage(from, pos.relative(direction, distance));
                var chunk = cubism$availableChunk(level, target);
                if (chunk == null) break;
                var face = layout.region(target.getX(), target.getZ());
                if (face == null || face == Face.SPACE) break;
                var neighbor = face == from ? pos : BlockPos.containing(layout.toStorage(face, source));
                var state = chunk.getBlockState(target);
                if (distance == 1) {
                    state.onNeighborChange(level, target, neighbor);
                    if (!state.isRedstoneConductor(level, target)) break;
                } else if (state.getWeakChanges(level, target)) {
                    level.neighborChanged(state, target, block, neighbor, false);
                }
            }
        }
        callback.cancel();
    }

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void cubism$readBlock(BlockPos pos, CallbackInfoReturnable<BlockState> callback) {
        Level level = (Level)(Object)this;
        PlanetLayout layout = PlanetLayouts.of(level);
        BlockPos real = cubism$owner(layout, pos);
        if (real == null || level.isOutsideBuildHeight(real)) return;
        var chunk = level.getChunkSource().getChunkNow(real.getX() >> 4, real.getZ() >> 4);
        // The storage strip outside its wedge holds no block to load while the owner is absent.
        callback.setReturnValue(chunk == null ? Blocks.AIR.defaultBlockState()
            : SeamStates.turn(chunk.getBlockState(real), layout.region(real.getX(), real.getZ()),
                layout.region(pos.getX(), pos.getZ())));
    }

    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void cubism$readFluid(BlockPos pos, CallbackInfoReturnable<FluidState> callback) {
        Level level = (Level)(Object)this;
        BlockPos real = cubism$owner(PlanetLayouts.of(level), pos);
        if (real == null || level.isOutsideBuildHeight(real)) return;
        var chunk = level.getChunkSource().getChunkNow(real.getX() >> 4, real.getZ() >> 4);
        callback.setReturnValue(chunk == null ? Fluids.EMPTY.defaultFluidState() : chunk.getFluidState(real));
    }

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
        at = @At("HEAD"), cancellable = true)
    private void cubism$writeBlock(BlockPos pos, BlockState state, int flags, int limit, CallbackInfoReturnable<Boolean> callback) {
        Level level = (Level)(Object)this;
        PlanetLayout layout = PlanetLayouts.of(level);
        BlockPos real = cubism$owner(layout, pos);
        if (real == null) return;
        callback.setReturnValue(false);
        if (level.isClientSide || level.isOutsideBuildHeight(real)) return;
        var chunk = level.getChunkSource().getChunkNow(real.getX() >> 4, real.getZ() >> 4);
        if (chunk == null) return;
        Face source = layout.region(pos.getX(), pos.getZ());
        Face target = layout.region(real.getX(), real.getZ());
        if (target == null || target == Face.SPACE) return;
        BlockState before = chunk.getBlockState(real);
        BlockState after = SeamStates.turn(state, source, target);
        if ((!before.isAir() && SeamStates.turn(before, target, source).isAir()) || (!state.isAir() && after.isAir())) return;
        callback.setReturnValue(level.setBlock(real, after, flags, limit));
    }
}
