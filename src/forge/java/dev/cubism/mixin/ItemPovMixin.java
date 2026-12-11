package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import dev.cubism.seam.PlanetItemClip;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemPovMixin {
    // Shoulder Surfing can construct the ray and Sable can run its traversal.
    @ModifyArg(method = "getPlayerPOVHitResult", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
    private static ClipContext cubism$foldItemShapes(ClipContext context) {
        ((PlanetItemClip) context).cubism$foldShapes();
        return context;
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
