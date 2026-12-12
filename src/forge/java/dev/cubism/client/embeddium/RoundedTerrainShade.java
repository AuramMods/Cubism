package dev.cubism.client.embeddium;

import dev.cubism.cube.PlanetGravity;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The directional shade of the block currently being meshed in a WorldSlice. */
public final class RoundedTerrainShade {
    private final Quaternionf toSurface = new Quaternionf();
    private final Vector3f normal = new Vector3f();
    private @Nullable PlanetLayout layout;
    private int x, y, z;
    private boolean hasBlock;
    private boolean computed;
    private boolean rounded;
    private float up, down, sideX, sideZ;

    public void install(@Nullable PlanetLayout layout) {
        this.layout = layout;
        clearBlock();
    }

    public void setBlock(int x, int y, int z) {
        if (layout == null) return;
        this.x = x;
        this.y = y;
        this.z = z;
        hasBlock = true;
        computed = false;
    }

    public void clearBlock() {
        hasBlock = false;
    }

    public boolean applies(BlockAndTintGetter world) {
        if (!hasBlock) return false;
        if (computed) return rounded;
        computed = true;
        rounded = false;

        var face = layout.region(x, z);
        if (face == null || face == Face.SPACE) return false;
        int height = y - layout.centerY();
        int across = Math.max(Math.abs(x - layout.offsetX(face)), Math.abs(z));
        if (height >= across + PlanetLayout.TERRAIN_ROUNDING || height > layout.atmosphereTop()) return false;

        var pull = PlanetGravity.pull(layout, new Vec3(x + .5, y + .5, z + .5), PlanetLayout.TERRAIN_ROUNDING);
        if (pull.horizontalDistanceSqr() < 1.0E-6) return false;
        float vertical = (float)-pull.y;
        toSurface.rotationTo(0, 1, 0, (float)-pull.x, vertical, (float)-pull.z).conjugate();

        up = world.getShade(Direction.UP, true);
        down = world.getShade(Direction.DOWN, true);
        float east = world.getShade(Direction.EAST, true);
        float north = world.getShade(Direction.NORTH, true);
        // At the diagonal the longitudinal and transverse side factors need the same value on both strips.
        float tilt = Mth.clamp((float)(Math.acos(Mth.clamp(vertical, -1, 1)) / (Math.PI / 4)), 0, 1);
        float averageSide = (east + north) * .5F;
        sideX = Mth.lerp(tilt, east, averageSide);
        sideZ = Mth.lerp(tilt, north, averageSide);
        rounded = true;
        return true;
    }

    public float shade(float x, float y, float z) {
        toSurface.transform(normal.set(x, y, z));
        float vertical = normal.y >= 0 ? up : down;
        return Math.min(1, normal.y * normal.y * vertical + normal.x * normal.x * sideX + normal.z * normal.z * sideZ);
    }
}
