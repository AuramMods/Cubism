package dev.cubism.mixin;

import com.mojang.datafixers.util.Pair;
import dev.cubism.worldgen.PlanetGenerator;
import dev.cubism.worldgen.PlanetStructureLocator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkGenerator.class)
public abstract class PlanetStructureLocateMixin {
    @Inject(method = "findNearestMapStructure", at = @At("HEAD"), cancellable = true)
    private void cubism$locate(ServerLevel level, HolderSet<Structure> wanted, BlockPos origin, int radius,
                              boolean skipReferenced, CallbackInfoReturnable<Pair<BlockPos, Holder<Structure>>> result) {
        if ((Object)this instanceof PlanetGenerator planet) {
            result.setReturnValue(PlanetStructureLocator.find(planet, level, wanted, origin, radius, skipReferenced));
        }
    }
}
