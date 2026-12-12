package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetInteraction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class PlanetReachMixin {
    @Inject(method = "distanceToSqr(DDD)D", at = @At("HEAD"), cancellable = true)
    private void cubism$playerDistance(double x, double y, double z, CallbackInfoReturnable<Double> result) {
        if (!((Object)this instanceof Player player)) return;
        var layout = PlanetLayouts.of(player.level());
        if (layout == null) return;
        var position = new Vec3(x, y, z);
        var target = PlanetInteraction.inPlayerFrame(layout, player, position);
        if (position != target) result.setReturnValue(player.position().distanceToSqr(target));
    }
}
