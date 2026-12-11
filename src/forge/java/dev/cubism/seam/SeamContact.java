package dev.cubism.seam;

import dev.cubism.Cubism;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public record SeamContact(BlockPos pos, BlockState state) {
    private static final TagKey<Block> ANY_FACE = TagKey.create(Registries.BLOCK,
        new ResourceLocation(Cubism.ID, "acts_on_any_face"));

    @Nullable
    public static SeamContact at(Level level, BlockPos pos) {
        var owner = PlanetInteraction.foldedTarget(level, pos);
        if (owner == null || level.isOutsideBuildHeight(owner.pos())) return null;
        var real = owner.pos();
        var chunk = level.getChunkSource().getChunkNow(real.getX() >> 4, real.getZ() >> 4);
        return chunk == null ? null : new SeamContact(real, chunk.getBlockState(real));
    }

    public static BlockPos realPosition(Level level, BlockPos pos) {
        var contact = at(level, pos);
        return contact == null ? pos : contact.pos();
    }

    // The supporting block is on its side in the entity's frame. Top-only effects use ordinary solid contact.
    public BlockState actingState() {
        return state.isAir() || state.is(ANY_FACE) || state.is(Blocks.WATER) || state.is(Blocks.BUBBLE_COLUMN)
            ? state : Blocks.STONE.defaultBlockState();
    }
}
