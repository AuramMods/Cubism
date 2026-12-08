package dev.cubism.client;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.time.PlanetTime;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Vector3f;

public record PlanetCelestial(Matrix3f axes, float localPhase) {
    private static final Vec3 AXIS = new Vec3(1, 1, 1).normalize();

    public static PlanetCelestial atCamera() {
        var game = Minecraft.getInstance();
        if (game.level == null) return null;
        var layout = PlanetLayouts.of(game.level);
        if (layout == null) return null;
        var camera = game.gameRenderer.getMainCamera();
        var block = camera.getBlockPosition();
        var face = layout.region(block.getX(), block.getZ());
        if (face == null) return null;
        long ticks = game.level.getDayTime();
        Vec3 sun = face.unrotate(PlanetTime.sunDirection(ticks));
        Vec3 axis = face.unrotate(AXIS);
        var axes = new Matrix3f().setColumn(0, sun.cross(axis).toVector3f())
            .setColumn(1, sun.toVector3f()).setColumn(2, axis.toVector3f());
        long local = ticks + PlanetTime.offset(layout, camera.getPosition());
        return new PlanetCelestial(axes, Math.floorMod(local, 24000L) / 24000f);
    }

    public Vector3f light(float height) {
        return axes.getColumn(1, new Vector3f()).mul(height);
    }

    public Matrix3f shadowRotation() {
        float sign = localPhase <= 0.5f ? 1 : -1;
        var side = axes.getColumn(0, new Vector3f()).mul(sign);
        var axis = axes.getColumn(2, new Vector3f());
        return new Matrix3f().setRow(0, axis).setRow(1, side).setRow(2, light(sign));
    }
}
