package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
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

    @ModifyVariable(method = cubism$hitMethod, at = @At("STORE"), ordinal = 1)
    private static AABB cubism$hitboxInProjectileFrame(AABB box, Level level, Entity projectile) {
        if (!(projectile instanceof Projectile)) return box;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return box;
        // Pehkui and the collision margin extend the box around the same horizontal center.
        var center = box.getCenter();
        var from = layout.region(Mth.floor(center.x), Mth.floor(center.z));
        var to = layout.region(projectile.getBlockX(), projectile.getBlockZ());
        return FaceEntityQuery.bounds(layout, from, to, box);
    }
}
