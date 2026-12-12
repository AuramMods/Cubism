package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Particle.class)
public abstract class ParticleMotionMixin {
    @Shadow @Final protected ClientLevel level;
    @Shadow protected double x, y, z;
    @Shadow protected double xo, yo, zo;
    @Shadow protected double xd, yd, zd;
    @Shadow protected boolean hasPhysics;
    @Shadow protected boolean onGround;
    @Shadow private boolean stoppedByCollision;
    @Shadow public abstract void setPos(double x, double y, double z);

    @Unique private Face cubism$moveFace;

    @Inject(method = "move", at = @At("HEAD"))
    private void cubism$rememberFace(double dx, double dy, double dz, CallbackInfo ci) {
        var layout = hasPhysics && !stoppedByCollision ? PlanetLayouts.of(level) : null;
        cubism$moveFace = layout == null ? null : layout.region(Mth.floor(x), Mth.floor(z));
    }

    @Inject(method = "move", at = @At("TAIL"))
    private void cubism$crossFold(double dx, double dy, double dz, CallbackInfo ci) {
        var from = cubism$moveFace;
        if (from == null || from == Face.SPACE) return;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        var cube = layout.toCube(from, new Vec3(x, y, z));
        var to = PlanetLayout.owner(cube.x, cube.y, cube.z);
        if (to == from) return;
        var next = layout.toStorage(to, cube);
        if (layout.region(Mth.floor(next.x), Mth.floor(next.z)) != to) return;

        // The old sample must move too, so interpolated sprites never sweep the storage gap.
        var previous = layout.toStorage(to, layout.toCube(from, new Vec3(xo, yo, zo)));
        var velocity = to.unrotate(from.rotate(new Vec3(xd, yd, zd)));
        setPos(next.x, next.y, next.z);
        xo = previous.x;
        yo = previous.y;
        zo = previous.z;
        xd = velocity.x;
        yd = velocity.y;
        zd = velocity.z;
        // These two flags describe contact along the departure face's vertical axis.
        onGround = false;
        stoppedByCollision = false;
    }
}
