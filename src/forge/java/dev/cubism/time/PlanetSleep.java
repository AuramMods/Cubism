package dev.cubism.time;

import dev.cubism.Cubism;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.SleepingTimeCheckEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetSleep {
    private PlanetSleep() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void checkTime(SleepingTimeCheckEvent event) {
        if (event.getResult() != Event.Result.DEFAULT) return;
        var player = event.getEntity();
        var level = player.level();
        var layout = PlanetLayouts.of(level);
        if (layout == null || level.dimensionType().hasFixedTime()) return;
        var bed = event.getSleepingLocation();
        var pos = bed.isPresent() ? Vec3.atCenterOf(bed.get()) : player.position();
        int darkness = PlanetTime.skyDarken(level, PlanetTime.angle(layout, level, pos));
        event.setResult(darkness >= 4 ? Event.Result.ALLOW : Event.Result.DENY);
    }
}
