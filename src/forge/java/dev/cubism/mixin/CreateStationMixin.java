package dev.cubism.mixin;

import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import dev.cubism.compat.create.TrackFaces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.trains.station.StationBlockEntity", remap = false)
public abstract class CreateStationMixin {
    @ModifyVariable(method = "assemble", at = @At("STORE"), name = "currentLocation")
    private TrackNodeLocation cubism$sharedAssemblyNode(TrackNodeLocation probe) {
        // Keep walking in the station's frame and resolve each lookup in the graph's frame.
        var position = probe.getLocation();
        var endpoint = TrackFaces.endpoint(probe.dimension, position);
        if (endpoint.equals(position)) return probe;
        var node = new TrackNodeLocation(endpoint).in(probe.dimension);
        node.yOffsetPixels = probe.yOffsetPixels;
        return node;
    }
}
