package dev.cubism.worldgen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class FeaturePlacement {
    public interface Region {
        boolean cubism$readDecoration(PlanetGenerator planet, BooleanSupplier place);
        boolean cubism$placeWholeFeature(BooleanSupplier place);
        boolean cubism$deferFeatureUpdates(Runnable update);
    }

    private record Write(BlockState state, int flags, int updateLimit) {}

    private final Map<BlockPos, Write> writes = new LinkedHashMap<>();
    private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
    private final List<Runnable> updates = new ArrayList<>();
    private final Set<BlockPos> virtualStone = new HashSet<>();
    private boolean clipped;

    public void clip() {
        clipped = true;
    }

    public void readVirtualStone(BlockPos pos) {
        virtualStone.add(pos.immutable());
    }

    public void setBlock(BlockPos pos, BlockState state, int flags, int updateLimit) {
        writes.put(pos.immutable(), new Write(state, flags, updateLimit));
        BlockEntity entity = blockEntities.get(pos);
        if (entity != null) {
            if (entity.getBlockState().is(state.getBlock())) entity.setBlockState(state);
            else blockEntities.remove(pos);
        }
    }

    @Nullable
    public BlockState getBlockState(BlockPos pos) {
        Write write = writes.get(pos);
        return write == null ? null : write.state();
    }

    @Nullable
    public BlockEntity getBlockEntity(BlockPos pos, BlockState state) {
        if (!state.hasBlockEntity()) return null;
        return blockEntities.computeIfAbsent(pos.immutable(), ownedPos ->
            ((EntityBlock)state.getBlock()).newBlockEntity(ownedPos, state));
    }

    public void deferUpdates(Runnable update) {
        updates.add(update);
    }

    public boolean finish(WorldGenRegion region) {
        if (clipped || touchesVirtualStone()) return false;
        writes.forEach((pos, write) -> region.setBlock(pos, write.state(), write.flags(), write.updateLimit()));
        // Let the region install the live entity so the chunk owns its lifecycle.
        blockEntities.forEach((pos, staged) -> {
            BlockEntity installed = region.getBlockEntity(pos);
            if (installed != null && installed.getType() == staged.getType()) installed.load(staged.saveWithoutMetadata());
        });
        updates.forEach(Runnable::run);
        return true;
    }

    private boolean touchesVirtualStone() {
        if (virtualStone.isEmpty() || writes.isEmpty()) return false;
        var neighbor = new BlockPos.MutableBlockPos();
        var directions = Direction.values();
        for (BlockPos pos : virtualStone) {
            for (Direction direction : directions) {
                // An iceberg can skip virtual stone without attempting the clipped write.
                if (writes.containsKey(neighbor.setWithOffset(pos, direction))) return true;
            }
        }
        return false;
    }
}
