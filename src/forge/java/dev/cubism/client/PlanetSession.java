package dev.cubism.client;

import dev.cubism.Cubism;
import dev.cubism.cube.PlanetGravity;
import dev.cubism.cube.PlanetLayout;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import dev.cubism.network.PlanetLayouts;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID, value = Dist.CLIENT)
public final class PlanetSession {
    private PlanetSession() {}

    @SubscribeEvent
    public static void alignCamera(ViewportEvent.ComputeCameraAngles event) {
        var camera = event.getCamera();
        var entity = camera.getEntity();
        if (entity == null) return;
        PlanetLayout layout = PlanetLayouts.of(entity.level());
        if (layout == null) return;
        Vec3 pos = camera.getPosition();
        var region = layout.region(camera.getBlockPosition().getX(), camera.getBlockPosition().getZ());
        if (region == null || region == PlanetLayout.Face.SPACE) return;
        // Use the same horizon as mouse input even when the camera eye is pushed away from a wall.
        Vec3 up = entity instanceof LocalPlayer player && !player.isPassenger() && !player.isSleeping()
            ? PlanetLook.up(player, layout, player.position()) : PlanetGravity.pull(layout, pos).scale(-1);
        if (up.x == 0 && up.z == 0 && up.y >= 0) return;
        double left = up.dot(new Vec3(camera.getLeftVector()));
        double vertical = up.dot(new Vec3(camera.getUpVector()));
        if (left * left + vertical * vertical > PlanetLook.POLE_EPSILON_SQUARED) {
            event.setRoll(event.getRoll() - (float)Math.toDegrees(Math.atan2(left, vertical)));
        }
    }

    @SubscribeEvent
    public static void debugPosition(CustomizeGuiOverlayEvent.DebugText event) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null) return;
        var face = layout.region(player.getBlockX(), player.getBlockZ());
        if (face == null) return;
        Vec3 cube = layout.toCube(face, player.position());
        event.getLeft().add(String.format(Locale.ROOT, "Planet %s / cube XYZ %.2f %.2f %.2f",
            face, cube.x, cube.y, cube.z));
    }

    @SubscribeEvent
    public static void disconnected(ClientPlayerNetworkEvent.LoggingOut event) {
        PlanetLayouts.clearClient();
    }
}
