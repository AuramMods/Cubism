package dev.cubism.client;

import dev.cubism.cube.PlanetGravity;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import javax.annotation.Nullable;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

public final class PlanetFlight {
    private static final ThreadLocal<Flight> active = new ThreadLocal<>();

    private PlanetFlight() {}

    public static void travel(LivingEntity entity, Vec3 input) {
        if (!(entity instanceof LocalPlayer player) || player.isPassenger()
            || !(player.getAbilities().flying || player.isFallFlying())) {
            entity.travel(input);
            return;
        }
        Frame frame = frame(player);
        if (frame == null) {
            entity.travel(input);
            return;
        }
        Flight flight = new Flight(player, frame, player.getYRot(), player.getXRot());
        float pitch = (float)Math.toDegrees(Math.asin(Mth.clamp(-frame.up.dot(player.getLookAngle()), -1, 1)));
        active.set(flight);
        try {
            flight.enter(0, pitch);
            player.travel(input);
        } finally {
            active.remove();
            flight.leave();
        }
    }

    public static void move(LivingEntity entity, MoverType type, Vec3 movement) {
        Flight flight = active.get();
        if (flight == null || flight.player != entity) {
            entity.move(type, movement);
            return;
        }
        float yaw = entity.getYRot();
        float pitch = entity.getXRot();
        flight.leave();
        try {
            entity.move(type, flight.frame.toStorage(movement));
        } finally {
            flight.enter(yaw, pitch);
        }
    }

    public static Vec3 lift(LocalPlayer player, Vec3 velocity) {
        var previous = player.getDeltaMovement();
        // Sable can already turn this impulse into the orientation of a moving sublevel.
        if (velocity.x != previous.x || velocity.z != previous.z) return velocity;
        Frame frame = frame(player);
        return frame == null ? velocity : previous.add(frame.up.scale(velocity.y - previous.y));
    }

    private static @Nullable Frame frame(LocalPlayer player) {
        var layout = PlanetLayouts.of(player.level());
        if (layout == null) return null;
        var face = layout.region(player.getBlockX(), player.getBlockZ());
        if (face == null || face == Face.SPACE) return null;
        Vec3 up = PlanetGravity.pull(layout, player.position().add(0, player.getBbHeight() * 0.5, 0)).scale(-1);
        if (up.x == 0 && up.z == 0) return null;
        Vec3 look = player.getLookAngle();
        Vec3 left = up.cross(look);
        // At a vertical look, the stored yaw still carries the player's heading.
        if (left.lengthSqr() <= 1e-6) {
            Vec3 heading = Vec3.directionFromRotation(0, player.getYRot());
            left = up.cross(heading);
            if (left.lengthSqr() <= 1e-6) left = new Vec3(0, 1, 0).cross(heading);
        }
        left = left.normalize();
        return new Frame(left, up, left.cross(up));
    }

    private record Frame(Vec3 left, Vec3 up, Vec3 forward) {
        Vec3 toStorage(Vec3 v) {
            return left.scale(v.x).add(up.scale(v.y)).add(forward.scale(v.z));
        }

        Vec3 toFlight(Vec3 v) {
            return new Vec3(v.dot(left), v.dot(up), v.dot(forward));
        }
    }

    private record Flight(LocalPlayer player, Frame frame, float worldYaw, float worldPitch) {
        void enter(float yaw, float pitch) {
            player.setDeltaMovement(frame.toFlight(player.getDeltaMovement()));
            player.setYRot(yaw);
            player.setXRot(pitch);
        }

        void leave() {
            player.setDeltaMovement(frame.toStorage(player.getDeltaMovement()));
            player.setYRot(worldYaw);
            player.setXRot(worldPitch);
        }
    }
}
