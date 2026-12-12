package dev.cubism.mixin;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.ITrackBlock;
import dev.cubism.compat.create.TrackFaces;
import dev.cubism.network.PlanetLayouts;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.trains.track.TrackPropagator", remap = false)
public abstract class CreateTrackUpgradeMixin {
    @Inject(method = "isValidGraphNodeLocation", at = @At("HEAD"), cancellable = true)
    private static void cubism$keepFold(TrackNodeLocation.DiscoveredLocation location,
                                        Collection<TrackNodeLocation.DiscoveredLocation> next, boolean first,
                                        CallbackInfoReturnable<Boolean> result) {
        // Advertising a forced node also promotes its preceding rail, which changes with traversal direction.
        if (TrackFaces.shared(location)) result.setReturnValue(true);
    }

    @Inject(method = "onRailAdded", at = @At("RETURN"))
    private static void cubism$retireFormerEnd(LevelAccessor world, BlockPos pos, BlockState state,
                                               CallbackInfoReturnable<TrackGraph> result) {
        if (!(world instanceof ServerLevel level) || result.getReturnValue() == null) return;
        var layout = PlanetLayouts.of(level);
        if (layout == null || pos.getY() > layout.firstOwnedY(pos.getX(), pos.getZ()) + 2L) return;
        var face = layout.region(pos.getX(), pos.getZ());
        if (face == null || !(state.getBlock() instanceof ITrackBlock track)) return;
        var railways = Create.RAILWAYS;
        for (var end : track.getConnected(level, pos, state, true, null)) {
            if (!level.dimension().equals(end.dimension)) continue;
            var at = end.getLocation();
            var owner = TrackFaces.face(layout, at);
            if (owner == face || owner == null) continue;
            var former = new TrackNodeLocation(layout.toStorage(face, layout.toCube(owner, at))).in(level);
            // Create has rebuilt the edges. An old save can retain its former endpoint as an isolated node.
            for (var graph : railways.getGraphs(level, former)) {
                var node = graph.locateNode(former);
                if (node == null || !graph.getConnectionsFrom(node).isEmpty()) continue;
                graph.removeNode(level, former);
                railways.sync.nodeRemoved(graph, node);
                if (graph.isEmpty()) {
                    railways.removeGraphAndGroup(graph);
                    railways.sync.graphRemoved(graph);
                }
                railways.markTracksDirty();
            }
        }
    }
}
