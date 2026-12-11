package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Player.class)
public abstract class PlayerEntityReachMixin {
    // Forge's default IForgePlayer.isCloseEnough uses the same reach and pick radius.
    public boolean isCloseEnough(Entity target, double reach) {
        var player = (Player)(Object)this;
        var layout = PlanetLayouts.of(player.level());
        var bounds = target.getBoundingBox().inflate(target.getPickRadius());
        if (layout != null && target.level() == player.level()) {
            var from = layout.region(target.getBlockX(), target.getBlockZ());
            var to = layout.region(player.getBlockX(), player.getBlockZ());
            bounds = FaceEntityQuery.bounds(layout, from, to, bounds);
        }
        return bounds.distanceToSqr(player.getEyePosition()) < reach * reach;
    }
}
