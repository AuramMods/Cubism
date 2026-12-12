package dev.cubism.seam;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.mixin.MinecartRailAccess;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.phys.Vec3;

public final class FoldedRail {
    private FoldedRail() {}

    public static @Nullable BlockPos remoteRail(Level level, PlanetLayout layout, BlockPos next) {
        if (!(level instanceof ServerLevel)) return null;
        if (layout == null || next.getY() > layout.firstOwnedY(next.getX(), next.getZ())) return null;
        BlockPos remote = null;
        for (int dy : new int[]{0, 1, -1}) {
            var cell = next.offset(0, dy, 0);
            var owner = BlockPos.of(layout.ownerNode(cell.asLong()));
            if (!level.hasChunkAt(owner) || !BaseRailBlock.isRail(level.getBlockState(owner))) continue;
            // An ordinary rail beside, above or below the exit already continues this track.
            if (owner.equals(cell)) return null;
            if (remote == null) remote = owner;
        }
        return remote;
    }

    record Landing(Face face, Vec3 position, Vec3 velocity, float yaw) {}

    static @Nullable Landing landing(ServerLevel level, PlanetLayout layout, Face from, AbstractMinecart cart) {
        var rail = cart.getCurrentRailPosition();
        if (rail.getY() > layout.firstOwnedY(rail.getX(), rail.getZ()) + 2L || !cart.canUseRail()) return null;
        var state = level.getBlockState(rail);
        if (!(state.getBlock() instanceof BaseRailBlock track)) return null;
        var motion = cart.getDeltaMovement();
        var exits = MinecartRailAccess.cubism$exits(track.getRailDirection(state, level, rail, cart));
        for (var end : List.of(exits.getFirst(), exits.getSecond())) {
            var way = new Vec3(end.getX(), 0, end.getZ());
            if (motion.dot(way) <= 0.001 || cart.position().subtract(Vec3.atCenterOf(rail)).dot(way) < 0) continue;
            var other = remoteRail(level, layout, rail.offset(end.getX(), 0, end.getZ()));
            if (other == null) continue;
            var to = layout.region(other.getX(), other.getZ());
            var away = Vec3.atLowerCornerOf(SeamStates.rotate(from, to, Direction.DOWN).getNormal());
            var next = level.getBlockState(other);
            var ends = MinecartRailAccess.cubism$exits(((BaseRailBlock) next.getBlock()).getRailDirection(next, level, other, cart));
            if (away.dot(Vec3.atLowerCornerOf(ends.getFirst())) >= 0 && away.dot(Vec3.atLowerCornerOf(ends.getSecond())) >= 0) continue;
            var entry = Vec3.atBottomCenterOf(other).subtract(away.scale(0.375));
            var feet = cart.getPos(entry.x, entry.y, entry.z);
            if (feet == null) continue;
            float turn = (float)Math.toDegrees(Math.atan2(away.z, away.x) - Math.atan2(way.z, way.x));
            return new Landing(to, feet, away.scale(motion.horizontalDistance()), cart.getYRot() + turn);
        }
        return null;
    }
}
