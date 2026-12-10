package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(BucketItem.class)
public abstract class BucketDestinationMixin {
    @ModifyVariable(method = "use", at = @At("STORE"), ordinal = 0)
    private BlockHitResult cubism$useOwningHit(BlockHitResult hit, Level level) {
        if (hit.getType() != HitResult.Type.BLOCK) return hit;
        var owner = PlanetInteraction.foldedTarget(level, hit.getBlockPos());
        return owner == null ? hit : owner.hit(hit);
    }

    // The permission check derives the clicked block from the original adjacent position and side.
    @ModifyVariable(method = "use", at = @At("STORE"), ordinal = 2,
        slice = @Slice(from = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/item/BucketItem;canBlockContainFluid(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z")))
    private BlockPos cubism$placeInOwningCell(BlockPos pos, Level level) {
        var owner = PlanetInteraction.foldedTarget(level, pos);
        return owner == null ? pos : owner.pos();
    }

    @Redirect(method = "emptyContents(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;"))
    private BlockPos cubism$retryInOwningCell(BlockPos clicked, Direction side, Player player, Level level) {
        var pos = clicked.relative(side);
        var owner = PlanetInteraction.foldedTarget(level, pos);
        return owner == null ? pos : owner.pos();
    }
}
