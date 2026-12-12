package dev.cubism.mixin;

import dev.cubism.worldgen.StructurePlacementClip;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StructurePiece.class)
public abstract class StructurePieceBoundsMixin {
    @Inject(method = "getBoundingBox", at = @At("HEAD"), cancellable = true)
    private void cubism$foldedBounds(CallbackInfoReturnable<BoundingBox> callback) {
        if (this instanceof StructurePlacementClip placement && placement.cubism$clip() != null) {
            callback.setReturnValue(placement.cubism$clip());
        }
    }
}
