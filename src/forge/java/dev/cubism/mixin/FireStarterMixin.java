package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({FlintAndSteelItem.class, FireChargeItem.class})
public abstract class FireStarterMixin {
    @Redirect(method = "useOn", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;"))
    private BlockPos cubism$fireInOwnerCell(BlockPos clicked, Direction side, UseOnContext context) {
        BlockPos next = clicked.relative(side);
        // The two placement checks and the use sound need the same position as the eventual block write.
        var target = PlanetInteraction.foldedTarget(context.getLevel(), next);
        return target == null ? next : target.pos();
    }
}
