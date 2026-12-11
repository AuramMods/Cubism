package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import dev.cubism.seam.PlanetMobTargeting;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NearestAttackableTargetGoal.class)
public abstract class NearestAttackableTargetMixin extends TargetGoal {
    protected NearestAttackableTargetMixin(Mob mob, boolean mustSee) {
        super(mob, mustSee);
    }

    @Redirect(method = "findTarget", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private <T extends LivingEntity> List<T> cubism$searchFoldedFaces(Level level, Class<T> type, AABB area,
                                                                    Predicate<? super T> filter) {
        var local = level.getEntitiesOfClass(type, area, filter);
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        return FaceEntityQuery.across(layout, layout.region(mob.getBlockX(), mob.getBlockZ()), area, local,
            bounds -> level.getEntitiesOfClass(type, bounds, filter));
    }

    @Redirect(method = "findTarget", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getNearestEntity(Ljava/util/List;Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;Lnet/minecraft/world/entity/LivingEntity;DDD)Lnet/minecraft/world/entity/LivingEntity;"))
    private <T extends LivingEntity> T cubism$nearestFoldedCreature(Level level, List<? extends T> candidates,
            TargetingConditions conditions, LivingEntity observer, double x, double y, double z) {
        return PlanetLayouts.of(level) == null ? level.getNearestEntity(candidates, conditions, observer, x, y, z)
            : cubism$nearest(candidates, conditions, observer, x, y, z);
    }

    @Redirect(method = "findTarget", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getNearestPlayer(Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;Lnet/minecraft/world/entity/LivingEntity;DDD)Lnet/minecraft/world/entity/player/Player;"))
    private Player cubism$nearestFoldedPlayer(Level level, TargetingConditions conditions,
                                             LivingEntity observer, double x, double y, double z) {
        return PlanetLayouts.of(level) == null ? level.getNearestPlayer(conditions, observer, x, y, z)
            : cubism$nearest(level.players(), conditions, observer, x, y, z);
    }

    @Unique
    private static <T extends LivingEntity> @Nullable T cubism$nearest(List<? extends T> candidates,
            TargetingConditions conditions, LivingEntity observer, double x, double y, double z) {
        T nearest = null;
        double best = Double.POSITIVE_INFINITY;
        var origin = new Vec3(x, y, z);
        for (T candidate : candidates) {
            if (!conditions.test(observer, candidate)) continue;
            // Keep the entity's distance semantics by projecting the query into its frame.
            var projected = PlanetMobTargeting.inFrame(candidate, origin);
            double distance = candidate.distanceToSqr(projected.x, projected.y, projected.z);
            if (distance < best) {
                best = distance;
                nearest = candidate;
            }
        }
        return nearest;
    }
}
