package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.TurnedContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HopperBlockEntity.class)
public abstract class HopperContainerMixin {
    @Shadow
    private static Container getContainerAt(Level level, double x, double y, double z) {
        throw new AssertionError();
    }

    @Inject(method = "getContainerAt(Lnet/minecraft/world/level/Level;DDD)Lnet/minecraft/world/Container;",
        at = @At("HEAD"), cancellable = true)
    private static void cubism$foldContainer(Level level, double x, double y, double z,
                                             CallbackInfoReturnable<Container> callback) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        BlockPos pos = BlockPos.containing(x, y, z);
        if (pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ())) return;
        var from = layout.region(pos.getX(), pos.getZ());
        if (from == null || from == Face.SPACE) return;
        var owner = layout.ownerStorage(from, pos);
        var to = layout.region(owner.getX(), owner.getZ());
        if (to == from) return;
        if (to == null || to == Face.SPACE || level.isOutsideBuildHeight(owner)
            || level.getChunkSource().getChunkNow(owner.getX() >> 4, owner.getZ() >> 4) == null) {
            callback.setReturnValue(null);
            return;
        }
        // Preserve the search box around a moving hopper while looking for container entities.
        var offset = new Vec3(x, y, z).subtract(Vec3.atCenterOf(pos));
        var target = Vec3.atCenterOf(owner).add(to.unrotate(from.rotate(offset)));
        var container = getContainerAt(level, cubism$insideCell(target.x, owner.getX()),
            cubism$insideCell(target.y, owner.getY()), cubism$insideCell(target.z, owner.getZ()));
        callback.setReturnValue(container instanceof WorldlyContainer sided ? new TurnedContainer(sided, from, to) : container);
    }

    // Rotating an inclusive lower boundary can land on the next block's exclusive upper boundary.
    @Unique
    private static double cubism$insideCell(double position, int cell) {
        return Math.max(cell, Math.min(Math.nextDown(cell + 1.0), position));
    }
}
