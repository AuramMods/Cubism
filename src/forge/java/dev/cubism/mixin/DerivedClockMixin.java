package dev.cubism.mixin;

import dev.cubism.time.PlanetCalendar;
import net.minecraft.world.level.storage.DerivedLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DerivedLevelData.class)
public abstract class DerivedClockMixin implements PlanetCalendar.Clock {
    @Unique private PlanetCalendar cubism$calendar;

    @Override
    public void cubism$calendar(PlanetCalendar calendar) {
        cubism$calendar = calendar;
    }

    @Inject(method = "getDayTime", at = @At("RETURN"), cancellable = true)
    private void cubism$localClock(CallbackInfoReturnable<Long> ci) {
        if (cubism$calendar != null) ci.setReturnValue(ci.getReturnValueJ() + cubism$calendar.offset());
    }
}
