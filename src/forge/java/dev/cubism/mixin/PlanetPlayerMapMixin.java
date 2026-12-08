package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetSurfacePaths;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MapItemSavedData.class)
public abstract class PlanetPlayerMapMixin {
    private static final String DECORATE = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;addDecoration(Lnet/minecraft/world/level/saveddata/maps/MapDecoration$Type;Lnet/minecraft/world/level/LevelAccessor;Ljava/lang/String;DDDLnet/minecraft/network/chat/Component;)V";
    @Shadow @Final public ResourceKey<Level> dimension;
    @Shadow @Final public byte scale;
    @Shadow @Final public int centerX;
    @Shadow @Final public int centerZ;
    @Shadow private void addDecoration(MapDecoration.Type type, LevelAccessor level, String key, double x, double z, double yaw, Component name) {
        throw new AssertionError();
    }

    @Redirect(method = "tickCarriedBy", at = @At(value = "INVOKE", ordinal = 0,
        target = DECORATE))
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

    private PlanetLayout cubism$mapLayout(LevelAccessor accessor) {
        if (accessor instanceof Level level) {
            return level.dimension() == dimension ? PlanetLayouts.of(level) : null;
        }
        // SavedData rebuilds its marker list with a null accessor during server-side NBT loading.
        var server = ServerLifecycleHooks.getCurrentServer();
        var level = server == null ? null : server.getLevel(dimension);
        return level == null ? null : PlanetLayouts.of(level);
    }

    private Vec3 cubism$mapCenter() {
        return new Vec3(centerX, PlanetLayout.SURFACE_Y, centerZ);
    }

    private void cubism$fixedDecoration(MapDecoration.Type type, LevelAccessor accessor, String key,
                                         double x, double z, double yaw, Component name) {
        var layout = cubism$mapLayout(accessor);
        if (layout != null) {
            // Live banners use block centers. Vanilla's NBT loader passes integer block coordinates.
            double offset = accessor == null && type != MapDecoration.Type.FRAME ? 0.5 : 0;
            var point = new Vec3(x + offset, PlanetLayout.SURFACE_Y, z + offset);
            var marker = PlanetSurfacePaths.fixedMarker(layout, cubism$mapCenter(), point, yaw);
            x = marker.position().x;
            z = marker.position().z;
            yaw = marker.yaw();
        }
        addDecoration(type, accessor, key, x, z, yaw, name);
    }

    @Redirect(method = "load", at = @At(value = "INVOKE", target = DECORATE))
    private static void cubism$restoreMarker(MapItemSavedData map, MapDecoration.Type type, LevelAccessor accessor,
                                            String key, double x, double z, double yaw, Component name) {
        ((PlanetPlayerMapMixin)(Object)map).cubism$fixedDecoration(type, accessor, key, x, z, yaw, name);
    }

    @Redirect(method = "tickCarriedBy", at = @At(value = "INVOKE", ordinal = 1, target = DECORATE))
    private void cubism$placeFrame(MapItemSavedData map, MapDecoration.Type type, LevelAccessor accessor,
                                  String key, double x, double z, double yaw, Component name) {
        cubism$fixedDecoration(type, accessor, key, x, z, yaw, name);
    }

    @Redirect(method = "toggleBanner", at = @At(value = "INVOKE", target = DECORATE))
    private void cubism$placeBanner(MapItemSavedData map, MapDecoration.Type type, LevelAccessor accessor,
                                   String key, double x, double z, double yaw, Component name) {
        cubism$fixedDecoration(type, accessor, key, x, z, yaw, name);
    }

    // Vanilla checks map range before looking up the banner entity at its real storage position.
    @ModifyVariable(method = "toggleBanner", at = @At("STORE"), ordinal = 2)
    private double cubism$bannerRangeX(double distance, LevelAccessor accessor, BlockPos pos) {
        var layout = cubism$mapLayout(accessor);
        return layout == null ? distance : (PlanetSurfacePaths.aim(layout, cubism$mapCenter(),
            Vec3.atCenterOf(pos)).x - centerX) / (1 << scale);
    }

    @ModifyVariable(method = "toggleBanner", at = @At("STORE"), ordinal = 3)
    private double cubism$bannerRangeZ(double distance, LevelAccessor accessor, BlockPos pos) {
        var layout = cubism$mapLayout(accessor);
        return layout == null ? distance : (PlanetSurfacePaths.aim(layout, cubism$mapCenter(),
            Vec3.atCenterOf(pos)).z - centerZ) / (1 << scale);
    }
}
