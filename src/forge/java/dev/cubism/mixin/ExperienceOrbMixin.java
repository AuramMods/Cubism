package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
    // The player distance check already finds folded neighbors, but the pull uses their storage coordinates.
    @ModifyVariable(method = "tick", at = @At("STORE"), ordinal = 0)
    private Vec3 cubism$foldPull(Vec3 delta) {
        var orb = (ExperienceOrb)(Object)this;
        var layout = PlanetLayouts.of(orb.level());
        if (layout == null) return delta;
        var target = orb.position().add(delta);
        var point = layout.inFrame(layout.region(orb.getBlockX(), orb.getBlockZ()), target);
        return point == target ? delta : point.subtract(orb.position());
    }
}
