package dev.cubism.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.time.PlanetTime;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class PlanetRainColumns {
    private final PlanetLayout layout;
    private final Face face;
    private final Face view;
    private final int anchor;
    private final int radius;
    private final Vec3 eye;
    private int centerVertex;
    private double slopeX;
    private double slopeZ;

    public PlanetRainColumns(PlanetLayout layout, Face face, Face view, Vec3 eye, int radius) {
        this.layout = layout;
        this.face = face;
        this.view = view;
        this.anchor = Mth.floor(eye.y);
        this.radius = radius;
        this.eye = eye;
    }

    public static boolean reaches(PlanetLayout layout, Face face, Vec3 eye, int radius) {
        int across = Math.max(Math.abs(Mth.floor(eye.x) - layout.offsetX(face)), Math.abs(Mth.floor(eye.z)));
        return Math.max(0, across - radius) <= Mth.floor(eye.y) - layout.centerY();
    }

    public int ground(Level level, BlockPos position, int height) {
        int x = position.getX();
        int z = position.getZ();
        int top = anchor + radius;
        if (anchor < layout.firstOwnedY(x, z)) return top;
        double inner = layout.radius() - PlanetTime.EDGE_BLEND;
        double up = anchor - layout.centerY() - inner;
        double localX = x - layout.offsetX(face);
        slopeX = up > 0 ? (localX - Mth.clamp(localX, -inner, inner)) / up : 0;
        slopeZ = up > 0 ? (z - Mth.clamp(z, -inner, inner)) / up : 0;
        if (slopeX == 0 && slopeZ == 0) return height;

        // Trace the slanted column from the sky so overhangs and wedge boundaries stop the rain.
        for (int y = top; y >= anchor - radius; y--) {
            int columnX = Mth.floor(x + 0.5 + slopeX * (y - anchor));
            int columnZ = Mth.floor(z + 0.5 + slopeZ * (y - anchor));
            if (y < layout.firstOwnedY(columnX, columnZ)
                    || y < level.getHeight(Heightmap.Types.MOTION_BLOCKING, columnX, columnZ))
                return Math.min(y + 1, top);
        }
        return anchor - radius;
    }

    public VertexConsumer vertex(BufferBuilder buffer, double x, double y, double z) {
        // Vanilla's billboard direction at the camera column divides by a zero-length vector.
        if (!Double.isFinite(x) || !Double.isFinite(z)) {
            int corner = centerVertex++ & 3;
            x = Mth.floor(eye.x) + 0.5 - eye.x + (corner == 1 || corner == 2 ? 0.5 : -0.5);
            z = Mth.floor(eye.z) + 0.5 - eye.z;
        }
        double shift = y + (eye.y - anchor);
        var relative = new Vec3(x + slopeX * shift, y, z + slopeZ * shift);
        var point = face == view ? relative : view.unrotate(face.rotate(relative));
        return buffer.vertex(point.x, point.y, point.z);
    }
}
