package dev.cubism.mixin;

import dev.cubism.client.FoldedSoundDistance;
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
        // Dynamic Surroundings prunes the source before the sound engine positions its channel.
        return FoldedSoundDistance.squared(listener, x, y, z);
    }
}
