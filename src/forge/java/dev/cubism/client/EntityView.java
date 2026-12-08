package dev.cubism.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public record EntityView(PlanetLayout layout, Face cameraFace, Face entityFace) {
    public static EntityView between(Entity entity, double cameraX, double cameraZ) {
        var layout = PlanetLayouts.of(entity.level());
        if (layout == null) return null;
        var from = layout.region(Mth.floor(cameraX), Mth.floor(cameraZ));
        var to = layout.region(entity.getBlockX(), entity.getBlockZ());
        return from == null || to == null || from == to ? null : new EntityView(layout, from, to);
    }

    public Vec3 cameraInEntityFrame(Vec3 camera) {
        return layout.toStorage(entityFace, layout.toCube(cameraFace, camera));
    }

    private Vec3 inCameraFrame(Vec3 point) {
        return layout.toStorage(cameraFace, layout.toCube(entityFace, point));
    }

    public Frustum frustum(Frustum original) {
        return new Frustum(original) {
            @Override
            public boolean isVisible(AABB box) {
                if (box.equals(net.minecraftforge.common.extensions.IForgeBlockEntity.INFINITE_EXTENT_AABB)) return true;
                // Face bases only permute and reverse axes, so opposite corners give the exact AABB.
                return original.isVisible(new AABB(inCameraFrame(new Vec3(box.minX, box.minY, box.minZ)),
                    inCameraFrame(new Vec3(box.maxX, box.maxY, box.maxZ))));
            }
        };
    }

    public PoseStack pose(PoseStack source) {
        var result = new PoseStack();
        result.last().pose().set(source.last().pose());
        result.last().normal().set(source.last().normal());
        var basis = new Matrix3f(axis(1, 0, 0), axis(0, 1, 0), axis(0, 0, 1));
        result.mulPose(new Quaternionf().setFromNormalized(basis));
        return result;
    }

    private Vector3f axis(int x, int y, int z) {
        return cameraFace.unrotate(entityFace.rotate(new Vec3(x, y, z))).toVector3f();
    }
}
