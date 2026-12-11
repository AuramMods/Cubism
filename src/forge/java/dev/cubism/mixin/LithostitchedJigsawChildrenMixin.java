package dev.cubism.mixin;

import dev.cubism.worldgen.JigsawTerrain;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.worldgen.lithostitched.worldgen.structure.AlternateJigsawGenerator$StructurePoolGenerator", remap = false)
public abstract class LithostitchedJigsawChildrenMixin {
    @Unique private int cubism$templateHeight;

    @ModifyVariable(method = "findValidChildPiece", at = @At("STORE"), ordinal = 0, remap = false)
    private BoundingBox cubism$templateHeight(BoundingBox template) {
        cubism$templateHeight = template.getYSpan();
        return template;
    }

    @Redirect(method = "findValidChildPiece", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/Shapes;m_83157_(Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/BooleanOp;)Z"), remap = false)
    private boolean cubism$checkChild(VoxelShape free, VoxelShape child, BooleanOp operation) {
        if (Shapes.joinIsNotEmpty(free, child, operation)) return true;
        var plan = JigsawTerrain.active();
        return plan != null && !plan.acceptChild(child, cubism$templateHeight);
    }
}
