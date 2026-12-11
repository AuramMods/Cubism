package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BoatItem.class)
public abstract class BoatItemMixin {
    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/Boat;setYRot(F)V"))
    private void cubism$placeFacingOwner(Boat boat, float yaw, Level level, Player player) {
        var turn = PlanetInteraction.frameChange(level, player.blockPosition(), boat.blockPosition());
        if (turn != null) yaw = turn.to().yawFrom(turn.from(), turn.direction(player.getViewVector(1.0F)));
        boat.setYRot(yaw);
    }
}
