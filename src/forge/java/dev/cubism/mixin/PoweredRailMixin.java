package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PoweredRailBlock.class)
public abstract class PoweredRailMixin {
    @Shadow protected abstract boolean isSameRailWithPower(Level level, BlockPos pos, boolean forward, int depth, RailShape axis);

    @Inject(method = "isSameRailWithPower", at = @At("HEAD"), cancellable = true)
    private void cubism$followRail(Level level, BlockPos pos, boolean forward, int depth, RailShape axis,
                                   CallbackInfoReturnable<Boolean> result) {
        if (!(level instanceof ServerLevel)) return;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        long node = layout.ownerNode(pos.asLong());
        if (node == pos.asLong()) return;
        var owner = BlockPos.of(node);
        var from = layout.region(pos.getX(), pos.getZ());
        var to = layout.region(owner.getX(), owner.getZ());
        if (to == null || !level.hasChunkAt(owner)) {
            result.setReturnValue(false);
            return;
        }
        var heading = axis == RailShape.EAST_WEST ? (forward ? Direction.WEST : Direction.EAST)
            : (forward ? Direction.SOUTH : Direction.NORTH);
        if (heading != SeamStates.rotate(to, from, Direction.UP)) {
            result.setReturnValue(false);
            return;
        }
        var away = SeamStates.rotate(from, to, Direction.DOWN);
        if (away.getAxis().isVertical()) {
            result.setReturnValue(false);
            return;
        }
        // The same rail candidate is being read in its own frame. Forge advances the search depth there.
        result.setReturnValue(isSameRailWithPower(level, owner, away == Direction.WEST || away == Direction.SOUTH,
            depth, away.getAxis() == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH));
    }
}
