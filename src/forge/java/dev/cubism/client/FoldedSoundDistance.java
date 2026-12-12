package dev.cubism.client;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class FoldedSoundDistance {
    private FoldedSoundDistance() {}

    public static double squared(Vec3 listener, double x, double y, double z) {
        var level = Minecraft.getInstance().level;
        var layout = level == null ? null : PlanetLayouts.of(level);
        if (layout == null) return listener.distanceToSqr(x, y, z);

        var face = layout.region(Mth.floor(listener.x), Mth.floor(listener.z));
        return listener.distanceToSqr(layout.inFrame(face, new Vec3(x, y, z)));
    }
}
