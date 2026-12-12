package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Explosion.class)
public abstract class ExplosionMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private double x;
    @Shadow @Final private double y;
    @Shadow @Final private double z;

    @Redirect(method = "explode", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/core/BlockPos;containing(DDD)Lnet/minecraft/core/BlockPos;"))
    private BlockPos cubism$rayCellOwner(double rayX, double rayY, double rayZ) {
        var pos = BlockPos.containing(rayX, rayY, rayZ);
        var layout = PlanetLayouts.of(level);
        if (layout == null) return pos;
        var face = layout.region(Mth.floor(x), Mth.floor(z));
        if (face == null || face == Face.SPACE) return pos;
        if (layout.region(pos.getX(), pos.getZ()) == face && pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ())) return pos;
        // Forge's calculator, block hooks and drops all need the same owning storage position.
        return layout.ownerStorage(face, pos);
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> cubism$blastTargets(Level world, @Nullable Entity source, AABB bounds) {
        var local = world.getEntities(source, bounds);
        var layout = PlanetLayouts.of(world);
        return layout == null ? local : FaceEntityQuery.across(layout, layout.region(Mth.floor(x), Mth.floor(z)),
            bounds, local, area -> world.getEntities(source, area));
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/Entity;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
    private double cubism$blastDistance(Entity entity, Vec3 center) {
        return entity.distanceToSqr(cubism$centerInTargetFrame(entity, center));
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getX()D"))
    private double cubism$targetX(Entity entity) {
        return cubism$inBlastFrame(cubism$knockbackOrigin(entity)).x;
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getY()D"))
    private double cubism$targetY(Entity entity) {
        return cubism$inBlastFrame(entity.position()).y;
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyeY()D"))
    private double cubism$targetEyeY(Entity entity) {
        return cubism$inBlastFrame(cubism$knockbackOrigin(entity)).y;
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getZ()D"))
    private double cubism$targetZ(Entity entity) {
        return cubism$inBlastFrame(cubism$knockbackOrigin(entity)).z;
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Explosion;getSeenPercent(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;)F"))
    private float cubism$blastExposure(Vec3 center, Entity entity) {
        return Explosion.getSeenPercent(cubism$centerInTargetFrame(entity, center), entity);
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void cubism$pushInTargetFrame(Entity entity, Vec3 contribution) {
        Vec3 velocity = entity.getDeltaMovement();
        Vec3 kick = contribution.subtract(velocity);
        Vec3 local = cubism$rotateKick(entity, kick);
        entity.setDeltaMovement(local == kick ? contribution : velocity.add(local));
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE", target =
        "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object cubism$recordPlayerKick(Map<Player, Vec3> players, Object player, Object kick) {
        return players.put((Player)player, cubism$rotateKick((Player)player, (Vec3)kick));
    }

    @Unique
    private Vec3 cubism$centerInTargetFrame(Entity entity, Vec3 center) {
        var layout = PlanetLayouts.of(level);
        return layout == null ? center : layout.inFrame(layout.region(entity.getBlockX(), entity.getBlockZ()), center);
    }

    @Unique
    private Vec3 cubism$inBlastFrame(Vec3 target) {
        var layout = PlanetLayouts.of(level);
        return layout == null ? target : layout.inFrame(layout.region(Mth.floor(x), Mth.floor(z)), target);
    }

    @Unique
    private static Vec3 cubism$knockbackOrigin(Entity target) {
        return new Vec3(target.getX(), target instanceof PrimedTnt ? target.getY() : target.getEyeY(), target.getZ());
    }

    @Unique
    private Vec3 cubism$rotateKick(Entity entity, Vec3 kick) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return kick;
        var from = layout.region(Mth.floor(x), Mth.floor(z));
        var to = layout.region(entity.getBlockX(), entity.getBlockZ());
        return from == null || to == null || from == to ? kick : to.unrotate(from.rotate(kick));
    }
}
