package dev.cubism.mixin;

import dev.cubism.worldgen.JigsawTerrain;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
public abstract class JigsawSurfaceChildrenMixin {
    @Unique private int cubism$templateHeight;

    @ModifyVariable(method = "tryPlacingChildren", at = @At("STORE"), ordinal = 1)
    private BoundingBox cubism$templateHeight(BoundingBox template) {
        cubism$templateHeight = template.getYSpan();
        return template;
    }

    @Redirect(method = "tryPlacingChildren", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/Shapes;joinIsNotEmpty(Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/BooleanOp;)Z"))
    private boolean cubism$checkChild(VoxelShape free, VoxelShape child, BooleanOp operation) {
        if (Shapes.joinIsNotEmpty(free, child, operation)) return true;
        JigsawTerrain plan = JigsawTerrain.active();
        return plan != null && !plan.acceptChild(child, cubism$templateHeight);
    }
}
