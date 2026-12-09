package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.SeamStates;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ComparatorBlock.class)
public abstract class ComparatorInputMixin {
    @Unique
    private static BlockPos cubism$input(Level level, BlockPos pos) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return pos;
        long owner = layout.ownerNode(pos.asLong());
        return owner == pos.asLong() ? pos : BlockPos.of(owner);
    }

    @Redirect(method = "getInputSignal", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState cubism$inputState(Level level, BlockPos pos) {
        var owner = cubism$input(level, pos);
        if (owner != pos && level.hasChunkAt(owner)) {
            var state = level.getBlockState(owner);
            if (state.hasAnalogOutputSignal()) return state;
        }
        return level.getBlockState(pos);
    }

    @Redirect(method = "getInputSignal", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/state/BlockState;getAnalogOutputSignal(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I"))
    private int cubism$readAnalog(BlockState state, Level level, BlockPos pos) {
        var owner = cubism$input(level, pos);
        return owner == pos || level.hasChunkAt(owner) ? state.getAnalogOutputSignal(level, owner) : 0;
    }

    @Shadow
    private ItemFrame getItemFrame(Level level, Direction direction, BlockPos pos) {
        throw new AssertionError();
    }

    @Redirect(method = "getInputSignal", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/ComparatorBlock;getItemFrame(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/entity/decoration/ItemFrame;"))
    private @Nullable ItemFrame cubism$inputFrame(ComparatorBlock comparator, Level level, Direction direction, BlockPos pos) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return getItemFrame(level, direction, pos);
        long node = layout.ownerNode(pos.asLong());
        if (node == pos.asLong()) return getItemFrame(level, direction, pos);
        var owner = BlockPos.of(node);
        if (!level.hasChunkAt(owner)) return null;
        var from = layout.region(pos.getX(), pos.getZ());
        var to = layout.region(owner.getX(), owner.getZ());
        if (to == null) return null;
        return getItemFrame(level, SeamStates.rotate(from, to, direction), owner);
    }
}
