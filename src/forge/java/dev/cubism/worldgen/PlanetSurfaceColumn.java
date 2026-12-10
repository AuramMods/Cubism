package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.BlockColumn;

public record PlanetSurfaceColumn(BlockColumn column, int floor, double taper) implements BlockColumn {
    public interface Context {
        PlanetLayout cubism$surfaceLayout();
    }

    @Override
    public BlockState getBlock(int y) {
        return column.getBlock(y);
    }

    @Override
    public void setBlock(int y, BlockState state) {
        if (y >= floor) column.setBlock(y, state);
    }
}
