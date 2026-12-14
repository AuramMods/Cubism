package dev.cubism.client;

import com.github.exopandora.shouldersurfing.client.ShoulderSurfing;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import java.util.function.Function;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

public interface ShoulderView {
    void cubism$rotate(Function<Vec3, Vector3d> transform);

    Runnable cubism$saveTurn(Face from, Face to);

    static Runnable serverTurn(LocalPlayer player, ClientboundPlayerPositionPacket packet) {
        if (player == null || !packet.getRelativeArguments().isEmpty()) return null;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null) return null;
        var from = layout.region(player.getBlockX(), player.getBlockZ());
        var to = layout.region(Mth.floor(packet.getX()), Mth.floor(packet.getZ()));
        if (from == null || to == null || from == to) return null;
        // A server-only crossing changes strips but keeps the body center continuous in cube space.
        double half = player.getBbHeight() * 0.5;
        var before = layout.toCube(from, player.position().add(0, half, 0));
        var after = layout.toCube(to, new Vec3(packet.getX(), packet.getY() + half, packet.getZ()));
        if (before.distanceToSqr(after) > PlanetLook.TELEPORT_DISTANCE_SQUARED) return null;
        var instance = ShoulderSurfing.getInstance();
        if (!instance.isShoulderSurfing() && !instance.isTemporaryFirstPerson()) return null;
        return ((ShoulderView)instance.getCamera()).cubism$saveTurn(from, to);
    }

    static void rotate(Function<Vec3, Vector3d> transform) {
        var instance = ShoulderSurfing.getInstance();
        if (instance.isShoulderSurfing() || instance.isTemporaryFirstPerson()) {
            ((ShoulderView)instance.getCamera()).cubism$rotate(transform);
        }
    }

    static void cross(Face from, Face to) {
        rotate(direction -> {
            Vec3 local = to.unrotate(from.rotate(direction));
            return new Vector3d(local.x, local.y, local.z);
        });
    }
}
