package dev.cubism.mixin;

import dev.cubism.worldgen.FeaturePlacement;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StructureTemplate.class)
public abstract class FeatureShapeUpdatesMixin {
    @Inject(method = "updateShapeAtEdge", at = @At("HEAD"), cancellable = true)
    private static void cubism$deferShapeUpdates(LevelAccessor level, int flags, DiscreteVoxelShape shape,
                                                 int x, int y, int z, CallbackInfo callback) {
        // Neighbor updates can schedule real ticks. Run them only for a committed feature.
        if (level instanceof WorldGenRegion region && ((FeaturePlacement.Region)region).cubism$deferFeatureUpdates(
            () -> StructureTemplate.updateShapeAtEdge(level, flags, shape, x, y, z))) callback.cancel();
    }
}
