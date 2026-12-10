package dev.cubism.seam;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FaceEntityQuery {
    private FaceEntityQuery() {}

    public static <T extends Entity> List<T> across(PlanetLayout layout, Face from, AABB box,
                                                      List<T> local, Function<AABB, List<T>> search) {
        if (from == null) return local;
        List<T> result = local;
        for (Face face : Face.values()) {
            if (face == from) continue;
            var area = bounds(layout, from, face, box);
            // A virtual image at a large radius can overlap a different storage strip.
            for (var entity : search.apply(area)) {
                if (layout.region(entity.getBlockX(), entity.getBlockZ()) != face || local.contains(entity)) continue;
                if (result == local) result = new ArrayList<>(local);
                result.add(entity);
            }
        }
        return result;
    }

    public static AABB bounds(PlanetLayout layout, Face from, Face to, AABB box) {
        if (from == null || to == null || from == to) return box;
        var min = layout.toCube(from, new Vec3(box.minX, box.minY, box.minZ));
        var max = layout.toCube(from, new Vec3(box.maxX, box.maxY, box.maxZ));
        // A face rotation permutes or reverses axes, so two opposite corners still bound the box.
        return new AABB(layout.toStorage(to, min), layout.toStorage(to, max));
    }
}
