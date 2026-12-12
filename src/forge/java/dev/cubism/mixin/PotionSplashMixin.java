package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import dev.cubism.seam.PlanetMobTargeting;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ThrownPotion.class)
public abstract class PotionSplashMixin {
    @Redirect(method = {"applySplash", "applyWater"}, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private <T extends LivingEntity> List<T> cubism$splashAcrossFold(Level level, Class<T> type, AABB area) {
        return cubism$collectSplashTargets(level, type, area, EntitySelector.NO_SPECTATORS);
    }

    @Redirect(method = "applyWater", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private <T extends LivingEntity> List<T> cubism$splashWaterAcrossFold(Level level, Class<T> type, AABB area,
                                                                        Predicate<? super T> filter) {
        return cubism$collectSplashTargets(level, type, area, filter);
    }

    @Unique
    private <T extends LivingEntity> List<T> cubism$collectSplashTargets(Level level, Class<T> type, AABB area,
                                                                        Predicate<? super T> filter) {
        var local = level.getEntitiesOfClass(type, area, filter);
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        var potion = (ThrownPotion)(Object)this;
        var face = layout.region(potion.getBlockX(), potion.getBlockZ());
        return FaceEntityQuery.across(layout, face, area, local, bounds -> level.getEntitiesOfClass(type, bounds, filter));
    }

    @Redirect(method = {"applySplash", "applyWater"}, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/projectile/ThrownPotion;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double cubism$measureSplashDistance(ThrownPotion potion, Entity target) {
        return PlanetMobTargeting.distanceToSqr(potion, target);
    }
}
