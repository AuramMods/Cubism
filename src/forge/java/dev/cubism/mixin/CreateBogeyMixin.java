package dev.cubism.mixin;

import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackGraph;
import dev.cubism.compat.create.TrackFaces;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.trains.entity.CarriageBogey", remap = false)
public abstract class CreateBogeyMixin {
    @Shadow public abstract ResourceKey<Level> getDimension();
    @Shadow public abstract TravellingPoint leading();

    @Redirect(method = {"getStress", "updateAngles"}, at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/entity/TravellingPoint;getPosition(Lcom/simibubi/create/content/trains/graph/TrackGraph;)Lnet/minecraft/world/phys/Vec3;", ordinal = 1))
    private Vec3 cubism$trailingWheel(TravellingPoint wheel, TrackGraph graph) {
        return TrackFaces.inFrame(getDimension(), leading().getPosition(graph), wheel.getPosition(graph));
    }

    @Redirect(method = "getAnchorPosition(Z)Lnet/minecraft/world/phys/Vec3;", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/entity/TravellingPoint;getPosition(Lcom/simibubi/create/content/trains/graph/TrackGraph;Z)Lnet/minecraft/world/phys/Vec3;", ordinal = 1))
    private Vec3 cubism$anchorWheel(TravellingPoint wheel, TrackGraph graph, boolean flipped) {
        return TrackFaces.inFrame(getDimension(), leading().getPosition(graph, flipped), wheel.getPosition(graph, flipped));
    }
}
