package dev.cubism.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public record StorageView(PlanetLayout layout, Face cameraFace, Face objectFace) {
    public static StorageView between(Level level, int x, int z, double cameraX, double cameraZ) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return null;
        var from = layout.region(Mth.floor(cameraX), Mth.floor(cameraZ));
        var to = layout.region(x, z);
        return from == null || to == null || from == to ? null : new StorageView(layout, from, to);
    }

    public Vec3 cameraInObjectFrame(Vec3 camera) {
        return layout.toStorage(objectFace, layout.toCube(cameraFace, camera));
    }

    public Vec3 inCameraFrame(Vec3 point) {
        return layout.toStorage(cameraFace, layout.toCube(objectFace, point));
    }

    public AABB bounds(AABB box) {
        if (box.equals(net.minecraftforge.common.extensions.IForgeBlockEntity.INFINITE_EXTENT_AABB)) return box;
        // A face basis permutes and reverses axes, so opposite corners give the exact bounds.
        return new AABB(inCameraFrame(new Vec3(box.minX, box.minY, box.minZ)),
            inCameraFrame(new Vec3(box.maxX, box.maxY, box.maxZ)));
    }

    public Frustum frustum(Frustum original) {
        return new Frustum(original) {
            @Override
            public boolean isVisible(AABB box) {
                return original.isVisible(bounds(box));
            }
        };
    }

    public PoseStack pose(PoseStack source) {
        var result = new PoseStack();
        result.last().pose().set(source.last().pose());
        result.last().normal().set(source.last().normal());
        rotate(result);
        return result;
    }

    public void placeBlock(PoseStack pose, BlockPos pos, Vec3 camera) {
        var offset = inCameraFrame(Vec3.atLowerCornerOf(pos)).subtract(camera);
        pose.translate(offset.x, offset.y, offset.z);
        rotate(pose);
    }

    public void rotate(PoseStack pose) {
        var basis = new Matrix3f(axis(1, 0, 0), axis(0, 1, 0), axis(0, 0, 1));
        pose.mulPose(new Quaternionf().setFromNormalized(basis));
    }

    private Vector3f axis(int x, int y, int z) {
        return cameraFace.unrotate(objectFace.rotate(new Vec3(x, y, z))).toVector3f();
    }
}
