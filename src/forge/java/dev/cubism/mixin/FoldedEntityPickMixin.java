package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ProjectileUtil.class)
public abstract class FoldedEntityPickMixin {
    @Unique
    private static final String cubism$pick = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;"
        + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;"
        + "Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;";

    @Redirect(method = cubism$pick, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private static List<Entity> cubism$pickAcrossFaces(Level level, Entity viewer, AABB box,
                                                       Predicate<Entity> filter) {
        var local = level.getEntities(viewer, box, filter);
        if (!(viewer instanceof Player)) return local;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        var face = layout.region(viewer.getBlockX(), viewer.getBlockZ());
        return FaceEntityQuery.across(layout, face, box, local, area -> level.getEntities(viewer, area, filter));
    }

    @ModifyVariable(method = cubism$pick, at = @At("STORE"), ordinal = 1)
    private static AABB cubism$boundsInView(AABB box, Entity viewer) {
        if (!(viewer instanceof Player)) return box;
        var layout = PlanetLayouts.of(viewer.level());
        if (layout == null) return box;
        // The pick radius and modded hitboxes have already been applied in the owning frame.
        var center = BlockPos.containing(box.getCenter());
        var from = layout.region(center.getX(), center.getZ());
        var to = layout.region(viewer.getBlockX(), viewer.getBlockZ());
        return FaceEntityQuery.bounds(layout, from, to, box);
    }
}
