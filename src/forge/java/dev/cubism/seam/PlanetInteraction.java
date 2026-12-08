package dev.cubism.seam;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class PlanetInteraction {
    private PlanetInteraction() {}

    public record Target(PlanetLayout layout, PlanetLayout.Face from, PlanetLayout.Face to, BlockPos pos) {
        public Direction direction(Direction direction) {
            return SeamStates.rotate(from, to, direction);
        }

        public BlockHitResult hit(BlockHitResult hit) {
            var point = layout.toStorage(to, layout.toCube(from, hit.getLocation()));
            return new BlockHitResult(point, direction(hit.getDirection()), pos, hit.isInside());
        }
    }

    public static Target foldedTarget(Player player, BlockPos pos) {
        var layout = PlanetLayouts.of(player.level());
        if (layout == null || pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ())) return null;
        var from = layout.region(pos.getX(), pos.getZ());
        if (from == null || from == PlanetLayout.Face.SPACE) return null;
        var real = layout.ownerStorage(from, pos);
        var to = layout.region(real.getX(), real.getZ());
        return to == null || to == from ? null : new Target(layout, from, to, real);
    }

    public static BlockPos reachPosition(Player player, BlockPos pos) {
        var layout = PlanetLayouts.of(player.level());
        return layout == null ? pos : BlockPos.containing(inPlayerFrame(layout, player, Vec3.atCenterOf(pos)));
    }

    public static Vec3 inPlayerFrame(PlanetLayout layout, Player player, Vec3 target) {
        var from = layout.region(Mth.floor(target.x), Mth.floor(target.z));
        var to = layout.region(player.getBlockX(), player.getBlockZ());
        if (from == null || to == null || from == to) return target;
        return layout.toStorage(to, layout.toCube(from, target));
    }
}
