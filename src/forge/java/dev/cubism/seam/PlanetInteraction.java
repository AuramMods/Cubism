package dev.cubism.seam;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class PlanetInteraction {
    private PlanetInteraction() {}

    public record Target(PlanetLayout layout, PlanetLayout.Face from, PlanetLayout.Face to, BlockPos pos) {
        public Direction direction(Direction direction) {
            return SeamStates.rotate(from, to, direction);
        }

        public Vec3 direction(Vec3 vector) {
            return to.unrotate(from.rotate(vector));
        }

        public BlockHitResult hit(BlockHitResult hit) {
            var point = layout.toStorage(to, layout.toCube(from, hit.getLocation()));
            return new BlockHitResult(point, direction(hit.getDirection()), pos, hit.isInside());
        }
    }

    public static Target foldedTarget(Level level, BlockPos pos) {
        var layout = PlanetLayouts.of(level);
        if (layout == null || pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ())) return null;
        var from = layout.region(pos.getX(), pos.getZ());
        if (from == null || from == PlanetLayout.Face.SPACE) return null;
        var real = layout.ownerStorage(from, pos);
        var to = layout.region(real.getX(), real.getZ());
        return to == null || to == from ? null : new Target(layout, from, to, real);
    }

    public static Target frameChange(Level level, BlockPos original, BlockPos destination) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return null;
        var from = layout.region(original.getX(), original.getZ());
        var to = layout.region(destination.getX(), destination.getZ());
        return from == null || to == null || from == to ? null : new Target(layout, from, to, destination);
    }

    public static BlockPos reachPosition(Player player, BlockPos pos) {
        var layout = PlanetLayouts.of(player.level());
        return layout == null ? pos : BlockPos.containing(inPlayerFrame(layout, player, Vec3.atCenterOf(pos)));
    }

    public static Vec3 inPlayerFrame(PlanetLayout layout, Player player, Vec3 target) {
        return layout.inFrame(layout.region(player.getBlockX(), player.getBlockZ()), target);
    }
}
