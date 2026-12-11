package dev.cubism.seam;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class PlanetItemClip extends ClipContext {
    public PlanetItemClip(Vec3 from, Vec3 to, Block block, Fluid fluid, Entity user) {
        super(from, to, block, fluid, user);
    }

    @Override
    public VoxelShape getBlockShape(BlockState state, BlockGetter reader, BlockPos pos) {
        var owner = loadedTarget(reader, pos);
        if (owner == null) return super.getBlockShape(state, reader, pos);
        var shape = super.getBlockShape(reader.getBlockState(owner.pos()), reader, owner.pos());
        return SeamStates.rotateShape(shape, owner.to(), owner.from());
    }

    @Override
    public VoxelShape getFluidShape(FluidState state, BlockGetter reader, BlockPos pos) {
        var owner = loadedTarget(reader, pos);
        if (owner == null) return super.getFluidShape(state, reader, pos);
        // The height of a fluid surface is measured along its owning face's up axis.
        var shape = super.getFluidShape(reader.getFluidState(owner.pos()), reader, owner.pos());
        return SeamStates.rotateShape(shape, owner.to(), owner.from());
    }

    private static PlanetInteraction.Target loadedTarget(BlockGetter reader, BlockPos pos) {
        if (!(reader instanceof Level level)) return null;
        var owner = PlanetInteraction.foldedTarget(level, pos);
        if (owner == null || level.isOutsideBuildHeight(owner.pos())) return null;
        return level.getChunkSource().getChunkNow(owner.pos().getX() >> 4, owner.pos().getZ() >> 4) == null ? null : owner;
    }
}
