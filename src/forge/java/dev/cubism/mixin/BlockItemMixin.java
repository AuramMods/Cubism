package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    @Redirect(method = "canPlace", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;isUnobstructed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Z"))
    private boolean cubism$unobstructedAcrossFaces(Level level, BlockState state, BlockPos pos, CollisionContext context) {
        if (!level.isUnobstructed(state, pos, context)) return false;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return true;
        var shape = state.getCollisionShape(level, pos, context);
        if (shape.isEmpty()) return true;
        var owner = layout.region(pos.getX(), pos.getZ());
        var placed = shape.move(pos.getX(), pos.getY(), pos.getZ());
        var neighbors = FaceEntityQuery.across(layout, owner, placed.bounds(), List.of(), bounds ->
            level.getEntities((Entity)null, bounds, entity -> entity.blocksBuilding && !entity.isSpectator() && !entity.isRemoved()));
        for (var entity : neighbors) {
            var face = layout.region(entity.getBlockX(), entity.getBlockZ());
            var body = FaceEntityQuery.bounds(layout, face, owner, entity.getBoundingBox());
            if (Shapes.joinIsNotEmpty(placed, Shapes.create(body), BooleanOp.AND)) return false;
        }
        return true;
    }
}
