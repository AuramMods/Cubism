package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ProjectileUtil.class)
public abstract class ProjectileCollisionMixin {
    @Unique
    private static final String cubism$hitMethod = "getEntityHitResult(Lnet/minecraft/world/level/Level;"
        + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;"
        + "Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;";

    @Redirect(method = cubism$hitMethod, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private static List<Entity> cubism$projectileTargets(Level level, Entity projectile, AABB search,
                                                         Predicate<Entity> filter) {
        var local = level.getEntities(projectile, search, filter);
        if (!(projectile instanceof Projectile)) return local;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        var face = layout.region(projectile.getBlockX(), projectile.getBlockZ());
        return FaceEntityQuery.across(layout, face, search, local, area -> level.getEntities(projectile, area, filter));
    }

    @Redirect(method = cubism$hitMethod, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private static AABB cubism$hitboxInProjectileFrame(Entity target, Level level, Entity projectile, Vec3 start,
                                                        Vec3 end, AABB search, Predicate<Entity> filter, float margin) {
        var box = target.getBoundingBox();
        if (!(projectile instanceof Projectile)) return box;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return box;
        var from = layout.region(target.getBlockX(), target.getBlockZ());
        var to = layout.region(projectile.getBlockX(), projectile.getBlockZ());
        return FaceEntityQuery.bounds(layout, from, to, box);
    }
}
