package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @Inject(method = "isValidSpawnPostitionForType", at = @At("HEAD"), cancellable = true)
    private static void cubism$spawnOnOwningFace(ServerLevel level, MobCategory category, StructureManager structures,
            ChunkGenerator generator, MobSpawnSettings.SpawnerData mob, BlockPos.MutableBlockPos pos,
            double playerDistanceSqr, CallbackInfoReturnable<Boolean> callback) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        int firstOwnedY = layout.firstOwnedY(pos.getX(), pos.getZ());
        // A folded floor read can succeed even though the spawn itself would use the wrong face.
        if (firstOwnedY != Integer.MAX_VALUE && pos.getY() < firstOwnedY) callback.setReturnValue(false);
    }
}
