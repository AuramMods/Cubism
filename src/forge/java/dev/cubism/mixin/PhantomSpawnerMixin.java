package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.time.PlanetTime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PhantomSpawner.class)
public abstract class PhantomSpawnerMixin {
    @Unique private static final int CUBISM_NIGHT = 5;

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getSkyDarken()I"))
    private int cubism$checkEachFace(ServerLevel level) {
        return PlanetLayouts.of(level) == null ? level.getSkyDarken() : CUBISM_NIGHT;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSpectator()Z"))
    private boolean cubism$skipDaylight(ServerPlayer player) {
        if (player.isSpectator()) return true;
        var level = player.serverLevel();
        var layout = PlanetLayouts.of(level);
        return layout != null && level.dimensionType().hasSkyLight()
                && PlanetTime.skyDarken(level, PlanetTime.angle(layout, level, player.position())) < CUBISM_NIGHT;
    }
}
