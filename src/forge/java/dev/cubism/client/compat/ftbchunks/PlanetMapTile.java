package dev.cubism.client.compat.ftbchunks;

import dev.ftb.mods.ftbchunks.client.gui.MapTileWidget;
import dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel;
import dev.ftb.mods.ftbchunks.client.map.MapRegion;
import dev.ftb.mods.ftblibrary.ui.GuiHelper;
import dev.ftb.mods.ftblibrary.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;

import static dev.cubism.client.compat.ftbchunks.PlanetMap.REGION;

public final class PlanetMapTile extends MapTileWidget {
    private final PlanetMap.Bounds tile, face;
    private PlanetMap.Bounds clip;

    public PlanetMapTile(RegionMapPanel parent, MapRegion region, PlanetMap.Bounds tile, PlanetMap.Bounds face) {
        super(parent, region);
        this.tile = tile;
        this.face = face;
    }

    public void place(int originX, int originY, int size) {
        double scale = (double)size / REGION;
        var pixels = tile.pixels(scale);
        clip = face.pixels(scale).move(-pixels.left(), -pixels.top());
        setPosAndSize(originX + pixels.left(), originY + pixels.top(), size, size);
    }

    @Override
    public void draw(GuiGraphics graphics, Theme theme, int screenX, int screenY, int width, int height) {
        if (clip.left() <= 0 && clip.top() <= 0 && clip.right() >= width && clip.bottom() >= height) {
            super.draw(graphics, theme, screenX, screenY, width, height);
            return;
        }
        var matrix = graphics.pose().last().pose();
        int clipX = Math.round((screenX + clip.left()) * matrix.m00() + matrix.m30());
        int clipY = Math.round((screenY + clip.top()) * matrix.m11() + matrix.m31());
        int endX = Math.round((screenX + clip.right()) * matrix.m00() + matrix.m30());
        int endY = Math.round((screenY + clip.bottom()) * matrix.m11() + matrix.m31());
        if (endX <= 0 || endY <= 0 || clipX >= getScreen().getGuiScaledWidth() || clipY >= getScreen().getGuiScaledHeight()) return;
        GuiHelper.pushScissor(getScreen(), clipX, clipY, endX - clipX, endY - clipY);
        try {
            super.draw(graphics, theme, screenX, screenY, width, height);
        } finally {
            GuiHelper.popScissor(getScreen());
        }
    }
}
