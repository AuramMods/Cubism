package dev.cubism.mixin;

import dev.cubism.compat.sable.PlanetSubLevels;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockPlaceContext.class)
public abstract class BlockPlaceContextMixin {
    @Inject(method = "getClickedPos", at = @At("RETURN"), cancellable = true)
    private void cubism$placementOwner(CallbackInfoReturnable<BlockPos> callback) {
        var context = (BlockPlaceContext)(Object)this;
        var level = context.getLevel();
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        var pos = callback.getReturnValue();
        var face = layout.region(pos.getX(), pos.getZ());
        if (face == Face.SPACE) {
            var owner = layout.ownerStorage(face, pos);
            if (!level.isOutsideBuildHeight(owner) && layout.region(owner.getX(), owner.getZ()) != null) {
                callback.setReturnValue(owner);
            }
        } else {
            var target = PlanetInteraction.foldedTarget(level, pos);
            if (target != null) callback.setReturnValue(target.pos());
        }
    }

    @Inject(method = "canPlace", at = @At("RETURN"), cancellable = true)
    private void cubism$requireBuildableFrame(CallbackInfoReturnable<Boolean> callback) {
        var context = (BlockPlaceContext)(Object)this;
        var level = context.getLevel();
        var layout = PlanetLayouts.of(level);
        if (layout == null || !callback.getReturnValue()) return;
        var pos = context.getClickedPos();
        var face = layout.region(pos.getX(), pos.getZ());
        if ((face == null || face == Face.SPACE)
                && !(ModList.get().isLoaded("sable") && PlanetSubLevels.contains(level, pos))) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "getNearestLookingDirection", at = @At("RETURN"), cancellable = true)
    private void cubism$turnLook(CallbackInfoReturnable<Direction> callback) {
        var turn = cubism$placementTurn();
        if (turn != null) callback.setReturnValue(turn.direction(callback.getReturnValue()));
    }

    // Sable can supply the ordering. Turn that result before vanilla promotes the clicked side.
    @ModifyVariable(method = "getNearestLookingDirections", at = @At("STORE"), ordinal = 0)
    private Direction[] cubism$turnLookOrder(Direction[] directions) {
        var turn = cubism$placementTurn();
        if (turn != null) {
            for (int i = 0; i < directions.length; i++) directions[i] = turn.direction(directions[i]);
        }
        return directions;
    }

    @Inject(method = "getNearestLookingVerticalDirection", at = @At("RETURN"), cancellable = true)
    private void cubism$turnVerticalLook(CallbackInfoReturnable<Direction> callback) {
        var turn = cubism$placementTurn();
        if (turn != null) {
            var player = ((BlockPlaceContext)(Object)this).getPlayer();
            callback.setReturnValue(turn.direction(player.getViewVector(1.0F)).y > 0 ? Direction.UP : Direction.DOWN);
        }
    }

    @Unique
    private PlanetInteraction.Target cubism$placementTurn() {
        var context = (BlockPlaceContext)(Object)this;
        var player = context.getPlayer();
        return player == null ? null
            : PlanetInteraction.frameChange(context.getLevel(), player.blockPosition(), context.getClickedPos());
    }
}
