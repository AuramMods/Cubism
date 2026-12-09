package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.RailState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RailState.class)
public abstract class RailStateMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private BlockPos pos;

    @Unique
    private @Nullable BlockPos cubism$remoteRail(BlockPos next) {
        if (!(level instanceof ServerLevel)) return null;
        var layout = PlanetLayouts.of(level);
        if (layout == null || next.getY() > layout.firstOwnedY(next.getX(), next.getZ())) return null;
        for (int dy : new int[]{0, 1, -1}) {
            var cell = next.offset(0, dy, 0);
            long node = layout.ownerNode(cell.asLong());
            if (node == cell.asLong()) continue;
            var owner = BlockPos.of(node);
            if (level.hasChunkAt(owner) && BaseRailBlock.isRail(level.getBlockState(owner))) return owner;
        }
        return null;
    }

    @Inject(method = "getRail", at = @At("RETURN"), cancellable = true)
    private void cubism$findRail(BlockPos next, CallbackInfoReturnable<RailState> result) {
        if (result.getReturnValue() == null) {
            var owner = cubism$remoteRail(next);
            if (owner != null) result.setReturnValue(new RailState(level, owner, level.getBlockState(owner)));
        }
    }

    @Inject(method = "hasRail", at = @At("RETURN"), cancellable = true)
    private void cubism$countRail(BlockPos next, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && cubism$remoteRail(next) != null) result.setReturnValue(true);
    }

    @Unique
    private BlockPos cubism$inRailFrame(BlockPos other) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return other;
        var view = layout.region(pos.getX(), pos.getZ());
        var from = layout.region(other.getX(), other.getZ());
        if (view == null || from == null || view == from) return other;
        return BlockPos.containing(layout.toStorage(view, layout.toCube(from, Vec3.atCenterOf(other))));
    }

    // Forge selects and writes each shape at its real position. Its list of ends is local to that rail.
    @ModifyArg(method = "connectsTo", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/block/RailState;hasConnection(Lnet/minecraft/core/BlockPos;)Z"))
    private BlockPos cubism$checkEnd(BlockPos other) {
        return cubism$inRailFrame(other);
    }

    @ModifyArg(method = "connectTo", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private Object cubism$addEnd(Object other) {
        return cubism$inRailFrame((BlockPos)other);
    }

    @ModifyArg(method = "connectTo", at = @At(value = "INVOKE", target = "Ljava/util/List;remove(Ljava/lang/Object;)Z"))
    private Object cubism$removeInvalidEnd(Object other) {
        return cubism$inRailFrame((BlockPos)other);
    }

    @ModifyArg(method = "removeSoftConnections", at = @At(value = "INVOKE", target = "Ljava/util/List;set(ILjava/lang/Object;)Ljava/lang/Object;"), index = 1)
    private Object cubism$retainEnd(Object other) {
        return cubism$inRailFrame((BlockPos)other);
    }
}
