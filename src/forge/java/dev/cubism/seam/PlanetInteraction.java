package dev.cubism.seam;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class PlanetInteraction {
    private PlanetInteraction() {}

    public static BlockHitResult owner(Player player, BlockHitResult hit) {
        var layout = PlanetLayouts.of(player.level());
        if (layout == null) return hit;
        BlockPos pos = hit.getBlockPos();
        if (pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ())) return hit;
        var from = layout.region(pos.getX(), pos.getZ());
        if (from == null || from == PlanetLayout.Face.SPACE) return hit;
        var real = layout.ownerStorage(from, pos);
        var to = layout.region(real.getX(), real.getZ());
        if (to == null || to == from) return hit;
        var point = layout.toStorage(to, layout.toCube(from, hit.getLocation()));
        return new BlockHitResult(point, SeamStates.rotate(from, to, hit.getDirection()), real, hit.isInside());
    }

    public static Vec3 inPlayerFrame(PlanetLayout layout, Player player, Vec3 target) {
        var from = layout.region(Mth.floor(target.x), Mth.floor(target.z));
        var to = layout.region(player.getBlockX(), player.getBlockZ());
        if (from == null || to == null || from == to) return target;
        return layout.toStorage(to, layout.toCube(from, target));
    }
}
