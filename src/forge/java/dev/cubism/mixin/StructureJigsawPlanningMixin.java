package dev.cubism.mixin;

import dev.cubism.worldgen.JigsawTerrain;
import dev.cubism.worldgen.NoisePlanetGenerator;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Structure.class)
public abstract class StructureJigsawPlanningMixin {
    @Shadow protected abstract Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context);

    @Redirect(method = "findValidGenerationPoint", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/Structure;findGenerationPoint(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;)Ljava/util/Optional;"))
    private Optional<Structure.GenerationStub> cubism$planJigsaw(Structure structure, Structure.GenerationContext context) {
        if (!(structure instanceof JigsawTerrain.Projected projected)) return findGenerationPoint(context);
        if (!projected.cubism$projectsToTerrain()) {
            var start = findGenerationPoint(context);
            if (context.chunkGenerator() instanceof NoisePlanetGenerator planet
                && context.registryAccess().registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.ANCIENT_CITY) == structure) {
                return start.map(stub -> planet.planAncientCity(stub, context.heightAccessor()));
            }
            return start;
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
