package dev.cubism.mixin;

import dev.cubism.worldgen.FeaturePlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LakeFeature.class)
public abstract class LakeFeatureMixin {
    @Redirect(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/WorldGenLevel;scheduleTick(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;I)V"))
    private void cubism$deferCarvingTick(WorldGenLevel level, BlockPos pos, Block block, int delay) {
        if (level instanceof WorldGenRegion region && ((FeaturePlacement.Region)region).cubism$deferFeatureUpdates(
            () -> level.scheduleTick(pos, block, delay))) return;
        level.scheduleTick(pos, block, delay);
    }
}
