package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.NearestLivingEntitySensor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NearestLivingEntitySensor.class)
public abstract class NearestLivingEntitySensorMixin {
    @Redirect(method = "doTick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/server/level/ServerLevel;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private List<LivingEntity> cubism$senseFoldedFaces(ServerLevel level, Class<LivingEntity> type, AABB area,
            Predicate<? super LivingEntity> filter, ServerLevel world, LivingEntity observer) {
        var local = level.getEntitiesOfClass(type, area, filter);
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        return FaceEntityQuery.across(layout, layout.region(observer.getBlockX(), observer.getBlockZ()), area, local,
            bounds -> level.getEntitiesOfClass(type, bounds, filter));
    }

    @Redirect(method = "doTick", at = @At(value = "INVOKE", target = "Ljava/util/List;sort(Ljava/util/Comparator;)V"))
    private void cubism$rankByFoldedDistance(List<LivingEntity> candidates, Comparator<LivingEntity> vanilla,
                                             ServerLevel level, LivingEntity observer) {
        var layout = PlanetLayouts.of(level);
        var face = layout == null ? null : layout.region(observer.getBlockX(), observer.getBlockZ());
        if (face == null) {
            candidates.sort(vanilla);
            return;
        }
        candidates.sort(Comparator.comparingDouble(candidate -> {
            var position = candidate.position();
            var local = layout.inFrame(face, position);
            return local == position ? observer.distanceToSqr(candidate) : observer.distanceToSqr(local);
        }));
    }
}
