package dev.cubism.compat.create;

import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import java.util.Collection;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TrackFaces {
    private TrackFaces() {}

    public static Vec3 endpoint(ResourceKey<Level> dimension, Vec3 end) {
        var layout = PlanetLayouts.forDimension(dimension);
        if (layout != null) {
            var face = face(layout, end);
            if (face != null && face != Face.SPACE) {
                var cube = layout.toCube(face, end);
                if (onFold(cube, face)) {
                    var owner = PlanetLayout.owner(cube.x, cube.y, cube.z);
                    return layout.toStorage(owner, cube);
                }
            }
        }
        return end;
    }

    public static boolean shared(TrackNodeLocation node) {
        var layout = PlanetLayouts.forDimension(node.dimension);
        if (layout == null) return false;
        var end = node.getLocation();
        var face = face(layout, end);
        return face != null && face != Face.SPACE && onFold(layout.toCube(face, end), face);
    }

    public static Collection<BlockPos> adjacent(TrackNodeLocation node, Collection<BlockPos> original) {
        var layout = PlanetLayouts.forDimension(node.dimension);
        if (layout == null) return original;
        var end = node.getLocation();
        var face = face(layout, end);
        if (face == null || face == Face.SPACE) return original;
        var cube = layout.toCube(face, end);
        if (!onFold(cube, face)) return original;
        var cells = new HashSet<BlockPos>();
        for (var side : Face.values()) {
            if (side == Face.SPACE || !onFold(cube, side)) continue;
            var at = layout.toStorage(side, cube);
            for (double x : new double[]{-0.125, 0.125}) {
                for (double y : new double[]{-0.125, 0.125}) {
                    for (double z : new double[]{-0.125, 0.125}) {
                        var block = BlockPos.containing(at.add(x, y, z));
                        if (layout.ownerNode(block.asLong()) == block.asLong()) cells.add(block);
                    }
                }
            }
        }
        return cells;
    }

    private static boolean onFold(Vec3 cube, Face side) {
        var cell = side.unrotate(cube);
        return cell.y > 0 && cell.y == Math.max(Math.abs(cell.x), Math.abs(cell.z));
    }

    public static Vec3 inFrame(ResourceKey<Level> dimension, Vec3 reference, Vec3 other) {
        if (dimension == null || reference == null || other == null) return other;
        var layout = PlanetLayouts.forDimension(dimension);
        if (layout == null) return other;
        var from = face(layout, other);
        var to = face(layout, reference);
        if (from == to || from == null || to == null || from == Face.SPACE || to == Face.SPACE) return other;
        return layout.toStorage(to, layout.toCube(from, other));
    }

    public record Segment(Vec3 start, Vec3 end) {}

    /** Both ends of a straight edge belong to one rail face, even when its shared node is stored on another. */
    public static Segment segment(TrackNodeLocation first, TrackNodeLocation last) {
        if (!first.dimension.equals(last.dimension)) return null;
        var layout = PlanetLayouts.forDimension(first.dimension);
        if (layout == null) return null;
        var a = first.getLocation();
        var b = last.getLocation();
        var from = face(layout, a);
        var to = face(layout, b);
        if (from == to || from == null || to == null || from == Face.SPACE || to == Face.SPACE) return null;
        var start = layout.toCube(from, a);
        var end = layout.toCube(to, b);
        if (onFold(start, to)) return new Segment(layout.toStorage(to, start), b);
        if (onFold(end, from)) return new Segment(a, layout.toStorage(from, end));
        return null;
    }

    public static Face face(PlanetLayout layout, Vec3 pos) {
        return layout.region(Mth.floor(pos.x), Mth.floor(pos.z));
    }
}
