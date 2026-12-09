package dev.cubism.mixin;

import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import dev.cubism.compat.create.TrackFaces;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.trains.graph.TrackNodeLocation", remap = false)
public abstract class CreateTrackNodeMixin {
    @Inject(method = "allAdjacent", at = @At("RETURN"), cancellable = true)
    private void cubism$trackNeighbors(CallbackInfoReturnable<Collection<BlockPos>> result) {
        result.setReturnValue(TrackFaces.adjacent((TrackNodeLocation)(Object)this, result.getReturnValue()));
    }
}
