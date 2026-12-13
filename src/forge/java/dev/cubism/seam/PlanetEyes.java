package dev.cubism.seam;

import dev.cubism.cube.PlanetGravity;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PlanetEyes {
    private static final double CLEARANCE = 0.06;

    private PlanetEyes() {}

    public static Vec3 position(Player player, Vec3 vanilla, double height) {
        if (player.isPassenger() || player.isSleeping() || player.isSpectator()) {
            return vanilla;
        }
        var level = player.level();
        var layout = PlanetLayouts.of(level);
        if (layout == null) return vanilla;
        var face = layout.region(Mth.floor(vanilla.x), Mth.floor(vanilla.z));
        if (face == null || face == Face.SPACE) return vanilla;

        double middle = player.getBbHeight() * 0.5;
        Vec3 center = vanilla.subtract(0, height - middle, 0);
        Vec3 up = PlanetGravity.playerUp(layout, center, player.getAbilities().flying);
        if (up.x == 0 && up.z == 0) return vanilla;

        Vec3 wanted = center.add(up.scale(height - middle));
        // The eye can leave the vanilla body box during a turn. Keep it on the near side of folded obstacles.
        Vec3 result = wanted;
        AABB sweep = new AABB(vanilla, wanted).inflate(CLEARANCE);
        if (!level.hasChunksAt(Mth.floor(sweep.minX), Mth.floor(sweep.minZ), Mth.floor(sweep.maxX), Mth.floor(sweep.maxZ))) {
            return vanilla;
        }
        for (var shape : level.getBlockCollisions(player, sweep)) {
            for (AABB part : shape.toAabbs()) {
                AABB margin = part.inflate(CLEARANCE);
                if (margin.contains(vanilla)) return vanilla;
                result = margin.clip(vanilla, result).orElse(result);
            }
        }
        return result;
    }
}
