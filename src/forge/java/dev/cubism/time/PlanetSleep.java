package dev.cubism.time;

import dev.cubism.Cubism;
import dev.cubism.network.PlanetLayouts;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.event.entity.player.SleepingTimeCheckEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetSleep {
    private PlanetSleep() {}

    @Nullable
    public static PlanetCalendar calendar(ServerLevel level) {
        if (!(level.getLevelData() instanceof PlanetCalendar.Clock) || PlanetLayouts.of(level) == null) return null;
        return level.getDataStorage().computeIfAbsent(PlanetCalendar::load, PlanetCalendar::new, "cubism_calendar");
    }

    @SubscribeEvent
    public static void load(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.getLevelData() instanceof PlanetCalendar.Clock clock) {
            clock.cubism$calendar(calendar(level));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void dawn(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        for (var player : level.players()) {
            if (!player.isSleeping()) continue;
            long now = level.getDayTime();
            var position = player.getSleepingPos().map(Vec3::atCenterOf).orElse(player.position());
            event.setTimeAddition(now + Math.floorMod(-now - PlanetTime.offset(layout, position), 24000L));
            return;
        }
    }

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
