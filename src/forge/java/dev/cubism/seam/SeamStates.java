package dev.cubism.seam;

import dev.cubism.cube.PlanetLayout.Face;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SeamStates {
    private record Turn(BlockState state, Face from, Face to) {}
    private static final Map<Turn, BlockState> CACHE = new ConcurrentHashMap<>();

    private SeamStates() {}

    public static BlockState turn(BlockState state, Face from, Face to) {
        if (state.isAir() || from == to) return state;
        return CACHE.computeIfAbsent(new Turn(state, from, to), SeamStates::compute);
    }

    public static Direction rotate(Face from, Face to, Direction direction) {
        Vec3 v = to.unrotate(from.rotate(Vec3.atLowerCornerOf(direction.getNormal())));
        return Direction.getNearest(v.x, v.y, v.z);
    }

    private static BlockState compute(Turn turn) {
        BlockState state = turn.state;
        BlockState turned = turnProperties(state, turn.from, turn.to);
        if (turned != null) {
            VoxelShape source = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            VoxelShape expected = rotateShape(source, turn.from, turn.to);
            if (!Shapes.joinIsNotEmpty(expected, turned.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), BooleanOp.NOT_SAME)) return turned;
        }
        return state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) ? state : Blocks.AIR.defaultBlockState();
    }

    public static VoxelShape rotateShape(VoxelShape source, Face from, Face to) {
        if (source.isEmpty() || source == Shapes.block() || from == to) return source;
        VoxelShape expected = Shapes.empty();
        for (var box : source.toAabbs()) {
            Vec3 a = to.unrotate(from.rotate(new Vec3(box.minX - 0.5, box.minY - 0.5, box.minZ - 0.5)));
            Vec3 b = to.unrotate(from.rotate(new Vec3(box.maxX - 0.5, box.maxY - 0.5, box.maxZ - 0.5)));
            expected = Shapes.or(expected, Shapes.box(Math.min(a.x,b.x) + 0.5, Math.min(a.y,b.y) + 0.5,
                Math.min(a.z,b.z) + 0.5, Math.max(a.x,b.x) + 0.5, Math.max(a.y,b.y) + 0.5, Math.max(a.z,b.z) + 0.5));
        }
        return expected;
    }

    private static @Nullable BlockState turnProperties(BlockState state, Face from, Face to) {
        BlockState out = state;
        for (Property<?> property : state.getProperties()) {
            Object value = state.getValue(property);
            Object turned;
            if (value instanceof Direction direction) {
                turned = rotate(from, to, direction);
            } else if (value instanceof Direction.Axis axis) {
                turned = rotate(from, to, Direction.get(Direction.AxisDirection.POSITIVE, axis)).getAxis();
            } else {
                continue;
            }
            if (!property.getPossibleValues().contains(turned)) {
                return null;
            }
            out = with(out, property, turned);
        }
        // Side flags, as on vines and mushroom blocks, move with their sides. A set flag that has no side to move to
        // cannot turn.
        BlockState sides = out;
        for (BooleanProperty property : PipeBlock.PROPERTY_BY_DIRECTION.values()) {
            if (state.hasProperty(property)) {
                sides = sides.setValue(property, false);
            }
        }
        for (Map.Entry<Direction, BooleanProperty> side : PipeBlock.PROPERTY_BY_DIRECTION.entrySet()) {
            if (!state.hasProperty(side.getValue()) || !state.getValue(side.getValue())) {
                continue;
            }
            BooleanProperty target = PipeBlock.PROPERTY_BY_DIRECTION.get(rotate(from, to, side.getKey()));
            if (!state.hasProperty(target)) {
                return null;
            }
            sides = sides.setValue(target, true);
        }
        out = sides;
        return out;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, Object value) {
        return state.setValue(property, property.getValueClass().cast(value));
    }
}
