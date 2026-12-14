package dev.cubism.client.compat.ftbchunks.mixin;

import dev.cubism.client.compat.ftbchunks.PlanetMap;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.ui.GuiHelper;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "art.arcane.auram.map.client.SurfaceOverviewClient", remap = false)
public abstract class SurfaceOverviewClientMixin {
    @Redirect(method = "draw", at = @At(value = "INVOKE",
        target = "Ldev/ftb/mods/ftblibrary/ui/GuiHelper;drawTexturedRect(Lnet/minecraft/client/gui/GuiGraphics;IIIILdev/ftb/mods/ftblibrary/icon/Color4I;FFFF)V"))
    private void cubism$drawFaces(GuiGraphics graphics, int left, int top, int width, int height, Color4I tint,
            float minU, float minV, float maxU, float maxV, GuiGraphics context, @Coerce Object view,
            int level, double scale, double originX, double originZ, int shade) {
        var map = PlanetMap.current();
        if (map == null) {
            GuiHelper.drawTexturedRect(graphics, left, top, width, height, tint, minU, minV, maxU, maxV);
            return;
        }
        var tile = new PlanetMap.Bounds(left, top, left + width, top + height);
        for (var panel : map.panels) {
            var moved = tile.move((int)Math.round(panel.shiftX * scale), (int)Math.round(panel.shiftZ * scale));
            var face = panel.bounds.pixels(scale).move((int)originX, (int)originZ);
            var clip = face.intersect(moved);
            if (clip == null) continue;
            GuiHelper.drawTexturedRect(graphics, clip.left(), clip.top(), clip.right() - clip.left(), clip.bottom() - clip.top(), tint,
                (float)(clip.left() - moved.left()) / width, (float)(clip.top() - moved.top()) / height,
                (float)(clip.right() - moved.left()) / width, (float)(clip.bottom() - moved.top()) / height);
        }
    }
}
