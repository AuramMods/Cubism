package dev.cubism.time;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;

/** Time skipped by sleepers in a dimension which otherwise borrows the Overworld clock. */
public final class PlanetCalendar extends SavedData {
    private long offset;

    public interface Clock {
        void cubism$calendar(PlanetCalendar calendar);
    }

    public static PlanetCalendar load(CompoundTag tag) {
        var calendar = new PlanetCalendar();
        calendar.offset = tag.getLong("Offset");
        return calendar;
    }

    public long offset() {
        return offset;
    }

    public void advance(long ticks) {
        offset += ticks;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("Offset", offset);
        return tag;
    }
}
