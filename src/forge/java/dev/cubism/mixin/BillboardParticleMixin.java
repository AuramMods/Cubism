package dev.cubism.mixin;

import dev.cubism.client.BillboardView;
import dev.cubism.client.StorageView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SingleQuadParticle.class)
public abstract class BillboardParticleMixin extends Particle implements BillboardView {
    protected BillboardParticleMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Override
    public Vec3 cubism$renderOrigin(Vec3 eye, float partial) {
        var view = StorageView.between(level, Mth.floor(x), Mth.floor(z), eye.x, eye.z);
        if (view == null) return eye;
        var point = new Vec3(Mth.lerp(partial, xo, x), Mth.lerp(partial, yo, y), Mth.lerp(partial, zo, z));
        // The sprite subtracts this origin before expanding its corners along the camera axes.
        return point.subtract(view.inCameraFrame(point).subtract(eye));
    }
}
