package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetSurfacePaths;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MapItemSavedData.class)
public abstract class PlanetPlayerMapMixin {
    @Shadow @Final public int centerX;
    @Shadow @Final public int centerZ;
    @Shadow private void addDecoration(MapDecoration.Type type, LevelAccessor level, String key, double x, double z, double yaw, Component name) {
        throw new AssertionError();
    }

    @Redirect(method = "tickCarriedBy", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;addDecoration(Lnet/minecraft/world/level/saveddata/maps/MapDecoration$Type;Lnet/minecraft/world/level/LevelAccessor;Ljava/lang/String;DDDLnet/minecraft/network/chat/Component;)V"))
    private void cubism$placePlayer(MapItemSavedData map, MapDecoration.Type type, LevelAccessor accessor, String key,
                                    double x, double z, double yaw, Component name, Player carrier, ItemStack stack) {
        var layout = accessor instanceof Level level ? PlanetLayouts.of(level) : null;
        if (layout != null) {
            Player player = carrier;
            if (!carrier.getName().getString().equals(key)) {
                player = null;
                for (var other : accessor.players()) {
                    if (other.getX() == x && other.getZ() == z && other.getName().getString().equals(key)) {
                        player = other;
                        break;
                    }
                }
            }
            if (player != null && player.level() == accessor && player.getX() == x && player.getZ() == z) {
                var center = new Vec3(centerX, PlanetLayout.SURFACE_Y, centerZ);
                var marker = PlanetSurfacePaths.playerMarker(layout, center, player.position(),
                    player.getBbHeight() * 0.5, player.getLookAngle(), yaw);
                x = marker.position().x;
                z = marker.position().z;
                yaw = marker.yaw();
            }
        }
        addDecoration(type, accessor, key, x, z, yaw, name);
    }
}
