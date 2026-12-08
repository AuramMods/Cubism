package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.time.PlanetTime;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(DaylightDetectorBlock.class)
public abstract class DaylightDetectorMixin {
    @Redirect(method = "updateSignalStrength", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getSkyDarken()I"))
    private static int cubism$darken(Level level, BlockState state, Level source, BlockPos pos) {
        var layout = PlanetLayouts.of(level);
        return layout == null ? level.getSkyDarken() : PlanetTime.skyDarken(level, PlanetTime.angle(layout, level, Vec3.atCenterOf(pos)));
    }

    @Redirect(method = "updateSignalStrength", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getSunAngle(F)F"))
    private static float cubism$sun(Level level, float partial, BlockState state, Level source, BlockPos pos) {
        var layout = PlanetLayouts.of(level);
        return layout == null ? level.getSunAngle(partial) : PlanetTime.angle(layout, level, Vec3.atCenterOf(pos));
    }
}
