package dev.cubism.mixin;

import com.simibubi.create.content.trains.entity.Carriage;
import dev.cubism.compat.create.TrackFaces;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.trains.entity.Train", remap = false)
public abstract class CreateTrainMixin {
    @Unique private ResourceKey<Level> cubism$couplerDimension;

    @Redirect(method = "tick", at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/simibubi/create/content/trains/entity/Carriage;getDimensionalIfPresent(Lnet/minecraft/resources/ResourceKey;)Lcom/simibubi/create/content/trains/entity/Carriage$DimensionalCarriageEntity;"))
    private Carriage.DimensionalCarriageEntity cubism$couplerFrame(Carriage carriage, ResourceKey<Level> dimension) {
        // Create ticks all trains from the Overworld. Use the dimension of the coupled anchors.
        cubism$couplerDimension = dimension;
        return carriage.getDimensionalIfPresent(dimension);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D", remap = true))
    private double cubism$couplerDistance(Vec3 leading, Vec3 trailing) {
        var dimension = cubism$couplerDimension;
        cubism$couplerDimension = null;
        return leading.distanceToSqr(TrackFaces.inFrame(dimension, leading, trailing));
    }
}
