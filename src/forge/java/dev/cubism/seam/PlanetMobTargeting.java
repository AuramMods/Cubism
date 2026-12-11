package dev.cubism.seam;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class PlanetMobTargeting {
    private PlanetMobTargeting() {}

    public static Vec3 inFrame(Entity observer, Vec3 point) {
        var layout = PlanetLayouts.of(observer.level());
        return layout == null ? point : layout.inFrame(layout.region(observer.getBlockX(), observer.getBlockZ()), point);
    }

    public static boolean acrossFold(Entity observer, Entity target) {
        if (observer.level() != target.level()) return false;
        var position = target.position();
        return inFrame(observer, position) != position;
    }

    public static BlockPos blockInFrame(Entity observer, Entity target) {
        if (observer.level() != target.level()) return target.blockPosition();
        var position = target.position();
        var local = inFrame(observer, position);
        return local == position ? target.blockPosition() : BlockPos.containing(local);
    }
}
