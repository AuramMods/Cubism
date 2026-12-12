package dev.cubism.mixin;

import dev.cubism.worldgen.PlanetLayers;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HeightRangePlacement.class)
public abstract class PlanetPlacementDensityMixin {
    @Shadow @Final private HeightProvider height;

    @Inject(method = "getPositions", at = @At("HEAD"), cancellable = true)
    private void cubism$scaleAttempts(PlacementContext context, RandomSource random, BlockPos origin,
                                      CallbackInfoReturnable<Stream<BlockPos>> ci) {
        if (((PlanetLayers.Context)context).cubism$layers() == null || !(height instanceof PlanetLayers.Range range)) return;
        double stretch = range.cubism$stretch(context);
        if (stretch == 1) return;

        int count = (int)stretch;
        if (random.nextFloat() < stretch - count) count++;
        Stream.Builder<BlockPos> positions = Stream.builder();
        for (int i = 0; i < count; i++) positions.add(origin.atY(height.sample(random, context)));
        ci.setReturnValue(positions.build());
    }
}
