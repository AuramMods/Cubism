package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem", remap = false)
public abstract class SableSubLevelTrackingMixin {
    @Redirect(method = "shouldLoad", at = @At(value = "INVOKE", target = "Lorg/joml/Vector3dc;distanceSquared(DDD)D"))
    private double cubism$foldDistance(Vector3dc body, double x, double y, double z, Player player, Vector3dc ignored) {
        var layout = PlanetLayouts.of(player.level());
        if (layout == null) return body.distanceSquared(x, y, z);
        var observer = BlockPos.containing(x, y, z);
        var position = layout.inFrame(layout.region(observer.getX(), observer.getZ()), new Vec3(body.x(), body.y(), body.z()));
        return position.distanceToSqr(x, y, z);
    }
}
