package dev.cubism.client.compat.ftbchunks;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.cube.PlanetSurfacePaths;
import dev.ftb.mods.ftblibrary.ui.ScreenWrapper;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class PlanetMap {
    public interface View {
        PlanetMap cubism$map();
    }

    public interface ClaimView {
        int cubism$edge(int chunkX, int chunkZ, int edge, boolean horizontal);
    }

    public static final int REGION = 512;
    public final PlanetLayout layout;
    public final List<Panel> panels;
    public boolean onFace;

    public PlanetMap(PlanetLayout layout) {
        this.layout = layout;
        int side = layout.radius() * 2;
        panels = List.of(new Panel(Face.UP, 0, 0), new Panel(Face.EAST, side, 0),
            new Panel(Face.DOWN, 2 * side, 0), new Panel(Face.WEST, -side, 0),
            new Panel(Face.NORTH, 0, -side), new Panel(Face.SOUTH, 0, side));
    }

    public static PlanetMap current() {
        return Minecraft.getInstance().screen instanceof ScreenWrapper wrapper && wrapper.getGui() instanceof View view
            ? view.cubism$map() : null;
    }

    public record Bounds(int left, int top, int right, int bottom) {
        public Bounds intersect(Bounds other) {
            int minX = Math.max(left, other.left);
            int minZ = Math.max(top, other.top);
            int maxX = Math.min(right, other.right);
            int maxZ = Math.min(bottom, other.bottom);
            return minX < maxX && minZ < maxZ ? new Bounds(minX, minZ, maxX, maxZ) : null;
        }

        public Bounds move(int offsetX, int offsetZ) {
            return new Bounds(left + offsetX, top + offsetZ, right + offsetX, bottom + offsetZ);
        }

        public Bounds union(Bounds other) {
            return new Bounds(Math.min(left, other.left), Math.min(top, other.top),
                Math.max(right, other.right), Math.max(bottom, other.bottom));
        }

        public Bounds pixels(double scale) {
            return new Bounds((int)Math.round(left * scale), (int)Math.round(top * scale),
                (int)Math.round(right * scale), (int)Math.round(bottom * scale));
        }
    }

    public final class Panel {
        public final Face face;
        public final int shiftX, shiftZ;
        public final Bounds bounds;

        private Panel(Face face, int centerX, int centerZ) {
            this.face = face;
            shiftX = centerX - layout.offsetX(face);
            shiftZ = centerZ;
            int radius = layout.radius();
            bounds = new Bounds(centerX - radius, centerZ - radius, centerX + radius, centerZ + radius);
        }
    }

    public Panel at(int mapX, int mapZ) {
        for (var panel : panels) {
            var bounds = panel.bounds;
            if (mapX >= bounds.left && mapX < bounds.right && mapZ >= bounds.top && mapZ < bounds.bottom) return panel;
        }
        return null;
    }

    public Panel forStorage(int blockX, int blockZ) {
        var face = layout.region(blockX, blockZ);
        for (var panel : panels) if (panel.face == face) return panel;
        return null;
    }

    public Bounds storageView(Bounds viewport) {
        Bounds view = null;
        for (var panel : panels) {
            var visible = panel.bounds.intersect(viewport);
            if (visible == null) continue;
            var storage = visible.move(-panel.shiftX, -panel.shiftZ);
            view = view == null ? storage : view.union(storage);
        }
        return view;
    }

    public Vec3 project(Vec3 position) {
        var surface = PlanetSurfacePaths.fromSurface(layout, position);
        var panel = forStorage(Mth.floor(surface.x), Mth.floor(surface.z));
        if (panel == null) return surface;
        var bounds = panel.bounds;
        return new Vec3(Mth.clamp(surface.x + panel.shiftX, bounds.left + 0.5, bounds.right - 0.5),
            surface.y, Mth.clamp(surface.z + panel.shiftZ, bounds.top + 0.5, bounds.bottom - 0.5));
    }
}
