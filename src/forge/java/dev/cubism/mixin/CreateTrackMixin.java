package dev.cubism.mixin;

import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import dev.cubism.compat.create.TrackFaces;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.trains.graph.TrackNodeLocation$DiscoveredLocation", remap = false)
public abstract class CreateTrackMixin {
    @ModifyVariable(method = "<init>(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true)
    private static Vec3 cubism$sharedEndpoint(Vec3 input, ResourceKey<Level> dimension, Vec3 end) {
        return TrackFaces.endpoint(dimension, input);
    }

    @Inject(method = "shouldForceNode", at = @At("RETURN"), cancellable = true)
    private void cubism$keepFold(CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && TrackFaces.shared((TrackNodeLocation)(Object)this)) result.setReturnValue(true);
    }
}
