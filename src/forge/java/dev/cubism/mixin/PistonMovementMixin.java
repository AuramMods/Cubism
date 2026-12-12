package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PistonBaseBlock.class)
public abstract class PistonMovementMixin {
    @Redirect(method = {"moveBlocks", "triggerEvent"}, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;setBlockEntity(Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
    private void cubism$placeMovingBlock(Level level, BlockEntity entity) {
        var layout = PlanetLayouts.of(level);
        var pos = entity.getBlockPos();
        if (layout == null || !(entity instanceof PistonMovingBlockEntity moving)
            || pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ())) {
            level.setBlockEntity(entity);
            return;
        }
        long node = layout.ownerNode(pos.asLong());
        if (node == pos.asLong()) {
            level.setBlockEntity(entity);
            return;
        }
        var owner = BlockPos.of(node);
        if (!level.hasChunkAt(owner)) return;
        var state = level.getBlockState(owner);
        if (!state.is(Blocks.MOVING_PISTON)) return;
        var from = layout.region(pos.getX(), pos.getZ());
        var to = layout.region(owner.getX(), owner.getZ());
        if (to == null) return;
        level.setBlockEntity(MovingPistonBlock.newMovingBlockEntity(owner, state,
            SeamStates.turn(moving.getMovedState(), from, to), SeamStates.rotate(from, to, moving.getDirection()),
            moving.isExtending(), moving.isSourcePiston()));
    }
}
