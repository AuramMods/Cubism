package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetInteraction;
import dev.cubism.seam.PlanetItemClip;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemPovMixin {
    // Keep the level's ray traversal, including any modded targets such as Sable sublevels.
    @Redirect(method = "getPlayerPOVHitResult", at = @At(value = "NEW", target =
        "(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/ClipContext$Block;Lnet/minecraft/world/level/ClipContext$Fluid;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/level/ClipContext;"))
    private static ClipContext cubism$foldItemShapes(Vec3 from, Vec3 to, ClipContext.Block block, ClipContext.Fluid fluid,
                                                     Entity user) {
        return PlanetLayouts.of(user.level()) == null ? new ClipContext(from, to, block, fluid, user)
            : new PlanetItemClip(from, to, block, fluid, user);
    }

    @Inject(method = "getPlayerPOVHitResult", at = @At("RETURN"), cancellable = true)
    private static void cubism$useOwningHit(Level level, Player player, ClipContext.Fluid fluid,
                                            CallbackInfoReturnable<BlockHitResult> callback) {
        var hit = callback.getReturnValue();
        if (hit.getType() != HitResult.Type.BLOCK) return;
        var owner = PlanetInteraction.foldedTarget(level, hit.getBlockPos());
        if (owner != null) callback.setReturnValue(owner.hit(hit));
    }
}
