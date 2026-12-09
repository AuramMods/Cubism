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
        var min = layout.toCube(from, new Vec3(box.minX, box.minY, box.minZ));
        var max = layout.toCube(from, new Vec3(box.maxX, box.maxY, box.maxZ));
        List<T> result = local;
        for (Face face : Face.values()) {
            if (face == from) continue;
            var area = new AABB(layout.toStorage(face, min), layout.toStorage(face, max));
            // A virtual image at a large radius can overlap a different storage strip.
            for (var entity : search.apply(area)) {
                if (layout.region(entity.getBlockX(), entity.getBlockZ()) != face || local.contains(entity)) continue;
                if (result == local) result = new ArrayList<>(local);
                result.add(entity);
            }
        }
        return result;
    }
}
