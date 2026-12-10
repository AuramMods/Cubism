package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.worldgen.PlanetStrongholds;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkGeneratorStructureState.class)
public abstract class PlanetStrongholdRingsMixin implements PlanetStrongholds.Rings {
    @Unique private PlanetLayout cubism$strongholdLayout;

    @Override
    public void cubism$useStrongholdLayout(PlanetLayout layout) {
        cubism$strongholdLayout = layout;
    }

    @Inject(method = "generateRingPositions", at = @At("HEAD"), cancellable = true)
    private void cubism$strongholdPositions(Holder<StructureSet> structures, ConcentricRingsStructurePlacement placement,
            CallbackInfoReturnable<CompletableFuture<List<ChunkPos>>> result) {
        if (cubism$strongholdLayout != null && structures.is(BuiltinStructureSets.STRONGHOLDS)) {
            var state = (ChunkGeneratorStructureState)(Object)this;
            result.setReturnValue(CompletableFuture.completedFuture(PlanetStrongholds.positions(cubism$strongholdLayout, state.getLevelSeed())));
        }
    }
}
