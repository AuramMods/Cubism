package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "org.orecruncher.dsurround.sound.SoundInstanceHandler", remap = false)
public abstract class DynamicSurroundingsSoundRangeMixin {
    @Redirect(method = "inRange(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/resources/sounds/SoundInstance;I)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(DDD)D", remap = true))
    private static double cubism$foldSoundRange(Vec3 listener, double x, double y, double z) {
        var level = Minecraft.getInstance().level;
        var layout = level == null ? null : PlanetLayouts.of(level);
        if (layout == null) return listener.distanceToSqr(x, y, z);

        // Dynamic Surroundings prunes the source before the sound engine positions its channel.
        var face = layout.region(Mth.floor(listener.x), Mth.floor(listener.z));
        return listener.distanceToSqr(layout.inFrame(face, new Vec3(x, y, z)));
    }
}
