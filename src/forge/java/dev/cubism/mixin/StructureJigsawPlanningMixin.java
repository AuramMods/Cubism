package dev.cubism.mixin;

import dev.cubism.worldgen.JigsawTerrain;
import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Structure.class)
public abstract class StructureJigsawPlanningMixin {
    @Shadow protected abstract Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context);

    @Redirect(method = "findValidGenerationPoint", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/Structure;findGenerationPoint(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;)Ljava/util/Optional;"))
    private Optional<Structure.GenerationStub> cubism$planSurface(Structure structure, Structure.GenerationContext context) {
        if (!(structure instanceof JigsawTerrain.Projected projected) || !projected.cubism$projectsToTerrain()) {
            return findGenerationPoint(context);
        }
        var plan = JigsawTerrain.forStart(context.chunkGenerator(), context.heightAccessor(), context.randomState(), context.chunkPos());
        if (plan == null) return findGenerationPoint(context);
        // Both planners choose the root before the biome check and grow the children from the deferred builder.
        return plan.plan(() -> findGenerationPoint(context)).map(stub -> new Structure.GenerationStub(
            stub.position(), stub.generator().mapLeft(generate -> builder -> plan.plan(() -> {
                generate.accept(builder);
                return null;
            }))));
    }
}
