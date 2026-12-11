package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import dev.cubism.seam.PlanetInteraction;
import dev.cubism.seam.PlanetMobTargeting;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Player.class)
public abstract class PlayerAttackMixin {
    @Redirect(method = "attack", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<LivingEntity> cubism$findSweepTargets(Level level, Class<LivingEntity> type, AABB area, Entity target) {
        var local = level.getEntitiesOfClass(type, area);
        var layout = PlanetLayouts.of(level);
        if (layout == null || target.level() != level) return local;

        // Forge's weapon hook supplies the bounds around the primary target.
        var face = layout.region(target.getBlockX(), target.getBlockZ());
        return FaceEntityQuery.across(layout, face, area, local, bounds -> level.getEntitiesOfClass(type, bounds));
    }

    @Redirect(method = "attack", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/player/Player;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double cubism$sweepDistance(Player player, Entity target) {
        return PlanetMobTargeting.distanceToSqr(player, target);
    }

    @Redirect(method = "attack", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"), require = 2)
    private void cubism$attackKnockback(LivingEntity receiver, double strength, double x, double z) {
        var attacker = (Player)(Object)this;
        var attackFrame = receiver.level() == attacker.level()
            ? PlanetInteraction.frameChange(attacker.level(), attacker.blockPosition(), receiver.blockPosition()) : null;
        if (attackFrame != null) {
            var direction = attackFrame.direction(new Vec3(x, 0, z));
            x = direction.x;
            z = direction.z;
        }
        receiver.knockback(strength, x, z);
    }
}
