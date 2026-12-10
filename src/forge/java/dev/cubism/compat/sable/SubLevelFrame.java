package dev.cubism.compat.sable;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public record SubLevelFrame(PlanetLayout layout, Face from, Face to) {
    static Face face(PlanetLayout layout, double x, double z) {
        return layout.region(Mth.floor(x), Mth.floor(z));
    }

    private static Face face(PlanetLayout layout, Pose3dc pose) {
        var point = pose.position();
        return face(layout, point.x(), point.z());
    }

    static Vec3 point(Vector3dc point) {
        return new Vec3(point.x(), point.y(), point.z());
    }

    static Vector3d vector(Vec3 point) {
        return new Vector3d(point.x, point.y, point.z);
    }

    Vec3 position(Vec3 point) {
        return layout.toStorage(to, layout.toCube(from, point));
    }

    Vec3 direction(Vec3 direction) {
        return to.unrotate(from.rotate(direction));
    }

    Quaterniond rotation() {
        return new Quaterniond().setFromNormalized(new Matrix3d()
            .setColumn(0, vector(direction(new Vec3(1, 0, 0))))
            .setColumn(1, vector(direction(new Vec3(0, 1, 0))))
            .setColumn(2, vector(direction(new Vec3(0, 0, 1)))));
    }

    private Pose3d pose(Pose3dc pose) {
        var turned = new Pose3d(pose);
        turned.position().set(vector(position(point(pose.position()))));
        turned.orientation().premul(rotation());
        return turned;
    }

    public static Pose3dc viewPose(Level level, Pose3dc pose, double cameraX, double cameraZ) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return pose;
        var from = face(layout, pose);
        var to = face(layout, cameraX, cameraZ);
        return from == null || to == null || from == to ? pose : new SubLevelFrame(layout, from, to).pose(pose);
    }

    public static Pose3d interpolate(Level level, Pose3dc previous, Pose3dc next, double amount, Pose3d output) {
        if (!interpolateAcrossFold(level, previous, next, amount, output)) previous.lerp(next, amount, output);
        return output;
    }

    public static boolean interpolateAcrossFold(Level level, Pose3dc previous, Pose3dc next, double amount, Pose3d output) {
        var layout = level == null ? null : PlanetLayouts.of(level);
        if (layout == null) return false;
        var from = face(layout, previous);
        var to = face(layout, next);
        if (from == null || to == null || from == to) return false;

        // Keep both poses in the same storage basis throughout the blend.
        if (amount < 1) next = new SubLevelFrame(layout, to, from).pose(next);
        else previous = new SubLevelFrame(layout, from, to).pose(previous);
        previous.lerp(next, amount, output);
        return true;
    }
}
