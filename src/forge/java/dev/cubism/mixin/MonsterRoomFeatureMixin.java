package dev.cubism.mixin;

import dev.cubism.worldgen.PlanetGenerator;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.MonsterRoomFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MonsterRoomFeature.class)
public abstract class MonsterRoomFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void cubism$checkSpawnerOwner(FeaturePlaceContext<NoneFeatureConfiguration> context,
                                          CallbackInfoReturnable<Boolean> callback) {
        // WorldGenRegion clips individual writes. Check the spawner before carving its room.
        if (context.chunkGenerator() instanceof PlanetGenerator planet && !planet.canDecorate(context.origin())) {
            callback.setReturnValue(false);
        }
    }
}
