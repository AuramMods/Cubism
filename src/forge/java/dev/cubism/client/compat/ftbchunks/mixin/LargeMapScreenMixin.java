package dev.cubism.client.compat.ftbchunks.mixin;

import dev.cubism.client.compat.ftbchunks.PlanetMap;
import dev.cubism.network.PlanetLayouts;
import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static dev.cubism.client.compat.ftbchunks.PlanetMap.REGION;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen", priority = 1100, remap = false)
public abstract class LargeMapScreenMixin implements PlanetMap.View {
    @Shadow @Final private RegionMapPanel regionPanel;
    @Shadow @Final private int minZoom;
    @Shadow private int zoom;
    @Shadow private boolean movedToPlayer;
    @Unique private PlanetMap cubism$map;
    @Unique private boolean cubism$centering;
    @Unique private boolean cubism$opened;

    @Override
    public PlanetMap cubism$map() {
        return cubism$map;
    }

    @Inject(method = "addWidgets", at = @At("HEAD"))
    private void cubism$selectPlanet(CallbackInfo ci) {
        var layout = PlanetLayouts.forDimension(((LargeMapScreen)(Object)this).currentDimension());
        cubism$map = layout == null ? null : new PlanetMap(layout);
    }

    @Inject(method = "drawDefaultBackground", at = @At("HEAD"))
    private void cubism$beginCenter(CallbackInfoReturnable<Boolean> cir) {
        cubism$centering = !movedToPlayer;
    }

    @Inject(method = "drawDefaultBackground", at = @At("RETURN"))
    private void cubism$centerSurface(CallbackInfoReturnable<Boolean> cir) {
        if (cubism$opened && !cubism$centering) return;
        boolean opening = !cubism$opened;
        cubism$opened = true;
        if (cubism$map == null) return;
        var screen = (LargeMapScreen)(Object)this;
        int radius = cubism$map.layout.radius();
        int fit = Math.min((screen.width - 48) * REGION / (16 * radius), (screen.height - 60) * REGION / (12 * radius));
        if (opening && fit >= Math.max(minZoom, 32)) {
            zoom = Math.max(minZoom, Math.min(zoom, fit - fit % 16));
            regionPanel.resetScroll();
            regionPanel.scrollTo((double)radius / REGION, -12.0 / screen.getRegionTileSize());
        } else {
            var player = Minecraft.getInstance().player;
            if (player != null && screen.currentDimension().equals(player.level().dimension())) {
                var focus = cubism$map.project(player.position());
                regionPanel.scrollTo(focus.x / REGION, focus.z / REGION);
            } else {
                regionPanel.scrollTo(0, 0);
            }
        }
    }

    @Inject(method = "mousePressed", at = @At(value = "INVOKE",
        target = "Ldev/ftb/mods/ftblibrary/ui/input/MouseButton;isRight()Z"), cancellable = true)
    private void cubism$skipEmptyWaypoint(CallbackInfoReturnable<Boolean> cir) {
        if (cubism$map != null && !cubism$map.onFace) cir.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At(value = "INVOKE",
        target = "Ldev/ftb/mods/ftbchunks/client/gui/RegionMapPanel;blockPos()Lnet/minecraft/core/BlockPos;"), cancellable = true)
    private void cubism$skipEmptyTeleport(CallbackInfoReturnable<Boolean> cir) {
        if (cubism$map != null && !cubism$map.onFace) cir.setReturnValue(true);
    }

    @ModifyVariable(method = "drawForeground", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
    private String cubism$skipEmptyCoordinates(String coordinates) {
        return cubism$map != null && !cubism$map.onFace ? "" : coordinates;
    }
}
