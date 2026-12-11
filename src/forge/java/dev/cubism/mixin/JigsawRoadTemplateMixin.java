package dev.cubism.mixin;

import dev.cubism.worldgen.JigsawRoadGrade;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StructureTemplate.class)
public abstract class JigsawRoadTemplateMixin {
    @Inject(method = "processBlockInfos(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Ljava/util/List;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;)Ljava/util/List;",
        at = @At("RETURN"), cancellable = true, remap = false)
    private static void cubism$gradeStreet(ServerLevelAccessor level, BlockPos origin, BlockPos reference,
        StructurePlaceSettings settings, List<StructureBlockInfo> blocks, @Nullable StructureTemplate template,
        CallbackInfoReturnable<List<StructureBlockInfo>> callback) {
        var processed = callback.getReturnValue();
        var graded = JigsawRoadGrade.gradeBlocks(level, origin, settings, blocks, processed);
        if (graded != processed) callback.setReturnValue(graded);
    }
}
