package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.time.PlanetTime;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Monster.class)
public abstract class MonsterSpawnLightMixin {
    // The separate thunder branch already supplies its own sky-light reduction.
    @Redirect(method = "isDarkEnoughToSpawn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/ServerLevelAccessor;getMaxLocalRawBrightness(Lnet/minecraft/core/BlockPos;)I"))
    private static int cubism$spawnBrightness(ServerLevelAccessor world, BlockPos position) {
        var level = world.getLevel();
        var layout = PlanetLayouts.of(level);
        if (layout == null) return world.getMaxLocalRawBrightness(position);
        float angle = PlanetTime.angle(layout, level, Vec3.atCenterOf(position));
        return world.getMaxLocalRawBrightness(position, PlanetTime.skyDarken(level, angle));
    }
}
