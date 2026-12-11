package dev.cubism.worldgen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;

public final class IceFeaturePlacement {
    public interface Region {
        boolean cubism$placeIceFeature(BooleanSupplier place);
    }

    private record Write(BlockState state, int flags, int updateLimit) {}

    private final Map<BlockPos, Write> writes = new LinkedHashMap<>();
    private boolean clipped;

    public void clip() {
        clipped = true;
    }

    public void setBlock(BlockPos pos, BlockState state, int flags, int updateLimit) {
        writes.put(pos.immutable(), new Write(state, flags, updateLimit));
    }

    public BlockState getBlockState(BlockPos pos) {
        Write write = writes.get(pos);
        return write == null ? null : write.state();
    }

    public boolean finish(WorldGenRegion region) {
        if (clipped) return false;
        writes.forEach((pos, write) -> region.setBlock(pos, write.state(), write.flags(), write.updateLimit()));
        return true;
    }
}
