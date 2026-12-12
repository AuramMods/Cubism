package dev.cubism.mixin;

import com.simibubi.create.content.trains.entity.CarriageBogey;
import dev.cubism.compat.create.TrackFaces;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.trains.entity.Carriage", remap = false)
public abstract class CreateCarriageMixin {
    @Shadow public abstract CarriageBogey leadingBogey();

    @Redirect(method = "updateContraptionAnchors", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/entity/CarriageBogey;getAnchorPosition(Z)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 cubism$trailingBogey(CarriageBogey trailing, boolean flipped) {
        var leading = leadingBogey();
        var anchor = trailing.getAnchorPosition(flipped);
        var dimension = leading.getDimension();
        if (dimension == null || !dimension.equals(trailing.getDimension())) return anchor;
        return TrackFaces.inFrame(dimension, leading.getAnchorPosition(), anchor);
    }
}
