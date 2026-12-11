package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import dev.cubism.seam.PlanetMobTargeting;
import java.util.List;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AreaEffectCloud.class)
public abstract class AreaEffectCloudMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<LivingEntity> cubism$collectCloudTargets(Level level, Class<LivingEntity> type, AABB area) {
        var local = level.getEntitiesOfClass(type, area);
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        var cloud = (AreaEffectCloud)(Object)this;
        return FaceEntityQuery.across(layout, layout.region(cloud.getBlockX(), cloud.getBlockZ()), area, local,
            bounds -> level.getEntitiesOfClass(type, bounds));
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getX()D"))
    private double cubism$cloudTargetX(LivingEntity target) {
        var cloud = (AreaEffectCloud)(Object)this;
        return PlanetMobTargeting.inFrame(cloud, target.position()).x;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getZ()D"))
    private double cubism$cloudTargetZ(LivingEntity target) {
        var cloud = (AreaEffectCloud)(Object)this;
        return PlanetMobTargeting.inFrame(cloud, target.position()).z;
    }
}
