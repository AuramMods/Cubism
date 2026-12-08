package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.SeamStates;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.VanillaInventoryCodeHooks;
import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VanillaInventoryCodeHooks.class)
public abstract class InventorySeamMixin {
    @Inject(method = "getItemHandler(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/core/Direction;)Ljava/util/Optional;",
        at = @At("HEAD"), cancellable = true, remap = false)
    private static void cubism$inventorySide(Level level, double x, double y, double z, Direction side,
                                              CallbackInfoReturnable<Optional<Pair<IItemHandler, Object>>> callback) {
        PlanetLayout layout = PlanetLayouts.of(level);
        if (layout == null) return;
        BlockPos pos = BlockPos.containing(x, y, z);
        var from = layout.region(pos.getX(), pos.getZ());
        if (from == null || from == PlanetLayout.Face.SPACE || pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ())) return;
        BlockPos owner = layout.ownerStorage(from, pos);
        var to = layout.region(owner.getX(), owner.getZ());
        if (to == null || to == PlanetLayout.Face.SPACE || level.isOutsideBuildHeight(owner)
            || level.getChunkSource().getChunkNow(owner.getX() >> 4, owner.getZ() >> 4) == null) {
            callback.setReturnValue(Optional.empty());
            return;
        }
        // Forge exposes sided inventories in the machine's storage frame.
        callback.setReturnValue(VanillaInventoryCodeHooks.getItemHandler(level, owner.getX(), owner.getY(), owner.getZ(),
            side == null ? null : SeamStates.rotate(from, to, side)));
    }
}
