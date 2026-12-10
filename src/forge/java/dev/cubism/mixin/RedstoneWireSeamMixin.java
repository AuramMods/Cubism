package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RedStoneWireBlock.class)
public abstract class RedstoneWireSeamMixin {
    @Redirect(method = "getConnectingSide(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Z)Lnet/minecraft/world/level/block/state/properties/RedstoneSide;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cubism$connectDust(BlockGetter getter, BlockPos pos) {
        return getter instanceof Level level ? cubism$readDust(level, pos) : getter.getBlockState(pos);
    }

    @Redirect(method = "updateIndirectNeighbourShapes",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cubism$updateDustShape(LevelAccessor getter, BlockPos pos) {
        return getter instanceof Level level ? cubism$readDust(level, pos) : getter.getBlockState(pos);
    }

    @Redirect(method = "updateIndirectNeighbourShapes",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;neighborShapeChanged(Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;II)V"))
    private void cubism$notifyDustShape(LevelAccessor getter, Direction side, BlockState neighbor, BlockPos pos,
                                       BlockPos neighborPos, int flags, int limit,
                                       BlockState wire, LevelAccessor level, BlockPos wirePos, int updateFlags,
                                       int updateLimit) {
        var layout = getter instanceof Level world ? PlanetLayouts.of(world) : null;
        if (layout != null) {
            long cell = pos.asLong();
            long owner = layout.ownerNode(cell);
            if (owner != cell) {
                var storage = BlockPos.of(owner);
                var face = layout.region(storage.getX(), storage.getZ());
                var source = BlockPos.containing(layout.inFrame(face, Vec3.atCenterOf(wirePos)));
                int dx = source.getX() - storage.getX();
                int dz = source.getZ() - storage.getZ();
                if (Math.abs(dx) + Math.abs(dz) == 1) {
                    // Rotating the old update direction points into the support. Dust needs the receiving side.
                    var connection = Direction.getNearest(dx, 0, dz);
                    var adjacent = storage.relative(connection);
                    getter.neighborShapeChanged(connection, getter.getBlockState(adjacent), storage, adjacent, flags, limit);
                    return;
                }
            }
        }
        getter.neighborShapeChanged(side, neighbor, pos, neighborPos, flags, limit);
    }

    @Redirect(method = {"calculateTargetStrength", "checkCornerChangeAt"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cubism$readNeighborDust(Level level, BlockPos pos) {
        return cubism$readDust(level, pos);
    }

    @Unique
    private static BlockState cubism$readDust(Level level, BlockPos pos) {
        var layout = PlanetLayouts.of(level);
        if (layout != null) {
            long cell = pos.asLong();
            long owner = layout.ownerNode(cell);
            if (owner != cell) {
                var storage = BlockPos.of(owner);
                var chunk = level.getChunkSource().getChunkNow(storage.getX() >> 4, storage.getZ() >> 4);
                if (chunk != null) {
                    // Dust loses its shape when turned onto a wall. These reads join the wire on its own face.
                    var state = chunk.getBlockState(storage);
                    if (state.is(Blocks.REDSTONE_WIRE)) return state;
                }
            }
        }
        return level.getBlockState(pos);
    }
}
