package dev.cubism.client;

import dev.cubism.Cubism;
import dev.cubism.cube.PlanetGravity;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

public final class PlanetLook {
    // Leave a small horizontal component to carry the screen heading through vanilla yaw and pitch.
    private static final double MAX_PITCH = 89.9;
    static final double POLE_EPSILON_SQUARED = 1.0E-6;
    private static final double TELEPORT_DISTANCE = 8;
    private static final double MIN_CARRY_COS = Math.cos(Math.toRadians(30));

    private PlanetLook() {}

    static Vec3 up(LocalPlayer player, PlanetLayout layout, Vec3 feet) {
        Vec3 center = feet.add(0, player.getBbHeight() * 0.5, 0);
        boolean flying = player.getAbilities().flying;
        if (!flying && !player.isFallFlying() && !Cubism.EDGE_CAMERA_TILT.get()) {
            return PlanetGravity.pull(layout, center, 2).scale(-1);
        }
        return PlanetGravity.playerUp(layout, center, flying);
    }

    private static boolean controls(LocalPlayer player, PlanetLayout layout) {
        if (player.isPassenger() || player.isSleeping() || player.isFallFlying()
            || Minecraft.getInstance().getCameraEntity() != player) return false;
        Face face = layout.region(player.getBlockX(), player.getBlockZ());
        return face != null && face != Face.SPACE;
    }

    // The game's sine table loses small mouse movements when a direction is converted back to angles.
    private static Vec3 look(float yaw, float pitch) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        return new Vec3(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
    }

    static Vec3 left(LocalPlayer player, Vec3 up) {
        return left(player.getYRot(), look(player.getYRot(), player.getXRot()), up);
    }

    private static Vec3 left(float storageYaw, Vec3 look, Vec3 up) {
        Vec3 left = up.cross(look);
        if (left.lengthSqr() > POLE_EPSILON_SQUARED) return left.normalize();
        // A teleport can place the look exactly on the pole. The camera still has a left axis there.
        double yaw = Math.toRadians(storageYaw);
        Vec3 screenLeft = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        return screenLeft.subtract(up.scale(screenLeft.dot(up))).normalize();
    }

    public static boolean turn(LocalPlayer player, double dx, double dy) {
        if (dx == 0 && dy == 0) return false;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null || !controls(player, layout)) return false;
        Vec3 up = up(player, layout, player.position());
        if (up.x == 0 && up.z == 0 && up.y >= 0) return false;

        Vec3 look = look(player.getYRot(), player.getXRot());
        Vec3 left = left(player.getYRot(), look, up);
        double pitch = Math.toDegrees(Math.atan2(-look.dot(up), look.dot(left.cross(up))));
        float yawChange = (float)dx * 0.15F;
        double pitchChange = Mth.clamp(pitch + (float)dy * 0.15F, -MAX_PITCH, MAX_PITCH) - pitch;
        Quaterniond turn = new Quaterniond().rotationAxis(-Math.toRadians(yawChange), up.x, up.y, up.z)
            .rotateAxis(Math.toRadians(pitchChange), left.x, left.y, left.z);
        rotate(player, look, turn, yawChange, (float)pitchChange);
        return true;
    }

    public static float walkYaw(LocalPlayer player, float yaw) {
        if (player.getAbilities().flying) return yaw;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null || !controls(player, layout)) return yaw;
        Vec3 up = up(player, layout, player.position());
        if (up.x == 0 && up.z == 0 && up.y >= 0) return yaw;
        Vec3 forward = left(player, up).cross(up);
        return forward.horizontalDistanceSqr() < 1.0E-12 ? yaw : (float)Math.toDegrees(Math.atan2(-forward.x, forward.z));
    }

    /** Carry the heading before the seam changes storage axes, while both positions are in one frame. */
    public static void carry(LocalPlayer player, PlanetLayout layout) {
        if (!controls(player, layout)) return;
        Vec3 previous = player.getPosition(0);
        double distance = previous.distanceToSqr(player.position());
        if (distance == 0 || distance > TELEPORT_DISTANCE * TELEPORT_DISTANCE) return;
        Vec3 before = up(player, layout, previous);
        Vec3 after = up(player, layout, player.position());
        if (before.distanceToSqr(after) < 1.0E-16 || before.dot(after) < MIN_CARRY_COS) return;

        // Otherwise the moving horizon can pass through a vertical look and flip both roll and W.
        Quaterniond carry = new Quaterniond().rotationTo(before.x, before.y, before.z, after.x, after.y, after.z);
        Vec3 look = look(player.getYRot(), player.getXRot());
        double pitch = Math.toDegrees(Math.asin(Mth.clamp(-look.dot(before), -1, 1)));
        if (Math.abs(pitch) > MAX_PITCH) {
            Vec3 left = left(player.getYRot(), look, before);
            double change = Mth.clamp(pitch, -MAX_PITCH, MAX_PITCH) - pitch;
            carry.rotateAxis(Math.toRadians(change), left.x, left.y, left.z);
        }
        rotate(player, look, carry, 0, 0);
    }

    private static void rotate(LocalPlayer player, Vec3 look, Quaterniond rotation, float mouseYaw, float mousePitch) {
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        Vector3d next = rotate(rotation, look);
        Vector3d previous = rotate(rotation, look(player.yRotO, player.xRotO));
        player.setYRot(yaw(next, yaw));
        player.setXRot(pitch(next));
        player.yRotO = yaw(previous, player.getYRot());
        player.xRotO = pitch(previous);
        shiftHand(player, player.getYRot() - yaw - mouseYaw, player.getXRot() - pitch - mousePitch);
    }

    private static Vector3d rotate(Quaterniond rotation, Vec3 look) {
        return rotation.transform(new Vector3d(look.x, look.y, look.z));
    }

    private static float yaw(Vector3d look, float near) {
        if (look.x * look.x + look.z * look.z < 1.0E-16) return near;
        return near + (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(-look.x, look.z)) - near);
    }

    private static float pitch(Vector3d look) {
        return (float)Math.toDegrees(Math.atan2(-look.y, Math.hypot(look.x, look.z)));
    }

    // Hand sway follows the visible mouse turn. A change of storage axes can add 180 degrees to yaw.
    public static void shiftHand(LocalPlayer player, float yaw, float pitch) {
        player.yBob += yaw;
        player.yBobO += yaw;
        player.xBob += pitch;
        player.xBobO += pitch;
    }
}
