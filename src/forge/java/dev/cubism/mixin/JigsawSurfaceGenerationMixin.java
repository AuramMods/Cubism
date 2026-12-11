package dev.cubism.mixin;

import dev.cubism.worldgen.JigsawTerrain;
import java.util.Optional;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(JigsawStructure.class)
public abstract class JigsawSurfaceGenerationMixin implements JigsawTerrain.Projected {
    @Shadow @Final private Optional<Heightmap.Types> projectStartToHeightmap;

    @Override
    public boolean cubism$projectsToTerrain() {
        return projectStartToHeightmap.isPresent();
    }

}
