package dev.cubism.client.compat.ftbchunks.mixin;

import dev.cubism.client.compat.ftbchunks.PlanetMap;
import dev.cubism.client.compat.ftbchunks.PlanetMapTile;
import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftbchunks.client.gui.MapTileWidget;
import dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.Widget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static dev.cubism.client.compat.ftbchunks.PlanetMap.REGION;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel", priority = 1100, remap = false)
public abstract class RegionMapPanelMixin {
    @Shadow @Final private LargeMapScreen largeMap;
    @Shadow private int regionMinX, regionMinZ, regionMaxX, regionMaxZ;
    @Shadow private int blockX, blockY, blockZ;

    @Inject(method = "updateMinMax", at = @At("HEAD"), cancellable = true)
    private void cubism$netBounds(CallbackInfo ci) {
        var map = ((PlanetMap.View)largeMap).cubism$map();
        if (map == null) return;
        int radius = map.layout.radius();
        int viewport = Math.max(largeMap.width, largeMap.height);
        int padding = Math.max(100, Mth.positiveCeilDiv(viewport, largeMap.getRegionTileSize()));
        regionMinX = regionMinZ = Math.floorDiv(-3 * radius, REGION) - padding;
        regionMaxX = 5 * radius / REGION + 1 + padding;
        regionMaxZ = 3 * radius / REGION + 1 + padding;
        ci.cancel();
    }

    @Redirect(method = "addWidgets", at = @At(value = "INVOKE", ordinal = 0,
        target = "Ldev/ftb/mods/ftbchunks/client/gui/RegionMapPanel;add(Ldev/ftb/mods/ftblibrary/ui/Widget;)V"))
    private void cubism$surfaceTiles(RegionMapPanel parent, Widget widget) {
        var map = ((PlanetMap.View)largeMap).cubism$map();
        if (map == null) {
            parent.add(widget);
            return;
        }
        var region = ((MapTileWidget)widget).region;
        int tileX = region.pos.x() * REGION;
        int tileZ = region.pos.z() * REGION;
        var storage = new PlanetMap.Bounds(tileX, tileZ, tileX + REGION, tileZ + REGION);
        for (var panel : map.panels) {
            var tile = storage.move(panel.shiftX, panel.shiftZ);
            if (panel.bounds.intersect(tile) != null) {
                parent.add(new PlanetMapTile(parent, region, tile, panel.bounds));
                break;
            }
        }
    }

    @Redirect(method = "alignWidgets", at = @At(value = "INVOKE",
        target = "Ldev/ftb/mods/ftblibrary/ui/Widget;setPosAndSize(IIII)Ldev/ftb/mods/ftblibrary/ui/Widget;"))
    private Widget cubism$placeTile(Widget widget, int left, int top, int width, int height) {
        if (!(widget instanceof PlanetMapTile tile)) return widget.setPosAndSize(left, top, width, height);
        tile.place(-regionMinX * width, -regionMinZ * height, width);
        return tile;
    }

    @Inject(method = "draw", at = @At(value = "INVOKE",
        target = "Ldev/ftb/mods/ftblibrary/ui/Panel;draw(Lnet/minecraft/client/gui/GuiGraphics;Ldev/ftb/mods/ftblibrary/ui/Theme;IIII)V"))
    private void cubism$unexploredFaces(GuiGraphics graphics, Theme theme, int screenX, int screenY, int width, int height, CallbackInfo ci) {
        var map = ((PlanetMap.View)largeMap).cubism$map();
        if (map == null) return;
        var parent = (RegionMapPanel)(Object)this;
        int size = largeMap.getRegionTileSize();
        int originX = screenX - (int)parent.getScrollX() - regionMinX * size;
        int originY = screenY - (int)parent.getScrollY() - regionMinZ * size;
        double scale = (double)size / REGION;
        for (var panel : map.panels) {
            var area = panel.bounds.pixels(scale).move(originX, originY);
            graphics.fill(area.left(), area.top(), area.right(), area.bottom(), 0xff2b343b);
            graphics.renderOutline(area.left(), area.top(), area.right() - area.left(), area.bottom() - area.top(), 0xff465861);
        }
    }

    @Inject(method = "draw", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 0,
        target = "Ldev/ftb/mods/ftbchunks/client/gui/RegionMapPanel;blockX:I"), cancellable = true)
    private void cubism$pickSurface(CallbackInfo ci) {
        var map = ((PlanetMap.View)largeMap).cubism$map();
        if (map == null) return;
        var panel = map.at(blockX, blockZ);
        map.onFace = panel != null;
        if (panel == null) {
            blockY = -32767;
            ci.cancel();
            return;
        }
        blockX -= panel.shiftX;
        blockZ -= panel.shiftZ;
    }

    @Inject(method = "addMouseOverText", at = @At("HEAD"), cancellable = true)
    private void cubism$skipEmptyTooltip(CallbackInfo ci) {
        var map = ((PlanetMap.View)largeMap).cubism$map();
        if (map != null && !map.onFace) ci.cancel();
    }
}
