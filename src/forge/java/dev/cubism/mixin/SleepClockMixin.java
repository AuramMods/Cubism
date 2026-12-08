package dev.cubism.mixin;

import dev.cubism.time.PlanetSleep;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerLevel.class)
public abstract class SleepClockMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setDayTime(J)V"))
    private void cubism$advanceAfterSleep(ServerLevel level, long target) {
        var calendar = PlanetSleep.calendar(level);
        if (calendar == null) level.setDayTime(target);
        else calendar.advance(target - level.getDayTime());
    }
}
