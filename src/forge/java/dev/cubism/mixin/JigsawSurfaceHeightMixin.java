package dev.cubism.mixin;

import dev.cubism.worldgen.JigsawTerrain;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChunkGenerator.class)
public abstract class JigsawSurfaceHeightMixin {
    @Redirect(method = "getFirstFreeHeight", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;getBaseHeight(IILnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/world/level/LevelHeightAccessor;Lnet/minecraft/world/level/levelgen/RandomState;)I"))
    private int cubism$jigsawHeight(ChunkGenerator generator, int x, int z, Heightmap.Types type,
                                  LevelHeightAccessor heights, RandomState random) {
        var plan = JigsawTerrain.active();
        if (plan != null && plan.samples(generator)) return plan.surfaceHeight(x, z, type);
        return generator.getBaseHeight(x, z, type, heights, random);
    }
}
