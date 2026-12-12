package dev.cubism.mixin;

import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import dev.cubism.compat.create.TrackFaces;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.trains.graph.TrackEdge", remap = false)
public abstract class CreateTrackEdgeMixin {
    @Shadow public TrackNode node1;
    @Shadow public TrackNode node2;
    @Shadow public abstract boolean isTurn();

    @Shadow public abstract Vec3 getPosition(TrackGraph graph, double t);
    @Shadow public abstract Vec3 getDirection(boolean fromFirst);

    @Inject(method = "canTravelTo", at = @At("HEAD"), cancellable = true)
    private void cubism$continueAcrossCorner(TrackEdge next, CallbackInfoReturnable<Boolean> result) {
        if (next.node1 != node2 || !TrackFaces.shared(node2.getLocation())) return;
        var layout = PlanetLayouts.forDimension(node2.getLocation().dimension);
        var from = TrackFaces.face(layout, getPosition(null, 0.5));
        var to = TrackFaces.face(layout, next.getPosition(null, 0.5));
        if (from == to || from == null || to == null || from == Face.SPACE || to == Face.SPACE) return;
        var up = new Vec3(0, 1, 0);
        var axis = from.rotate(up).cross(to.rotate(up));
        var heading = from.rotate(getDirection(false));
        // A quarter turn takes the old surface normal onto the new one around the common edge.
        var turned = axis.cross(heading).add(axis.scale(axis.dot(heading)));
        result.setReturnValue(to.unrotate(turned).dot(next.getDirection(true)) > 0.875);
    }

    @Inject(method = "getLength", at = @At("HEAD"), cancellable = true)
    private void cubism$railLength(CallbackInfoReturnable<Double> result) {
        if (isTurn()) return;
        var segment = TrackFaces.segment(node1.getLocation(), node2.getLocation());
        if (segment != null) result.setReturnValue(segment.start().distanceTo(segment.end()));
    }

    @Inject(method = "getPosition", at = @At("HEAD"), cancellable = true)
    private void cubism$railPosition(TrackGraph graph, double distance, CallbackInfoReturnable<Vec3> result) {
        if (isTurn()) return;
        var segment = TrackFaces.segment(node1.getLocation(), node2.getLocation());
        if (segment != null) result.setReturnValue(segment.start().lerp(segment.end(), distance));
    }
}
