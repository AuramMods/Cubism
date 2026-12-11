package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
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
    private void cubism$requireTerrainFace(CallbackInfoReturnable<Boolean> callback) {
        var context = (BlockPlaceContext)(Object)this;
        var layout = PlanetLayouts.of(context.getLevel());
        if (layout == null || !callback.getReturnValue()) return;
        var pos = context.getClickedPos();
        var face = layout.region(pos.getX(), pos.getZ());
        if (face == null || face == Face.SPACE) callback.setReturnValue(false);
    }

    @Redirect(method = {"getNearestLookingDirection", "getNearestLookingDirections"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/core/Direction;orderedByNearest(Lnet/minecraft/world/entity/Entity;)[Lnet/minecraft/core/Direction;"))
    private Direction[] cubism$turnLookOrder(Entity player) {
        var directions = Direction.orderedByNearest(player);
        var context = (BlockPlaceContext)(Object)this;
        var turn = PlanetInteraction.frameChange(context.getLevel(), player.blockPosition(), context.getClickedPos());
        if (turn != null) {
            // Vanilla subsequently puts the clicked side first, in the same frame as this ordering.
            for (int i = 0; i < directions.length; i++) directions[i] = turn.direction(directions[i]);
        }
        return directions;
    }

    @Inject(method = "getNearestLookingVerticalDirection", at = @At("RETURN"), cancellable = true)
    private void cubism$turnVerticalLook(CallbackInfoReturnable<Direction> callback) {
        var context = (BlockPlaceContext)(Object)this;
        var player = context.getPlayer();
        if (player == null) return;
        var turn = PlanetInteraction.frameChange(context.getLevel(), player.blockPosition(), context.getClickedPos());
        if (turn != null) {
            callback.setReturnValue(turn.direction(player.getViewVector(1.0F)).y > 0 ? Direction.UP : Direction.DOWN);
        }
    }
}
