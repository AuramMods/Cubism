package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import dev.cubism.seam.PlanetMobTargeting;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Ravager.class)
public abstract class RavagerRoarMixin {
    @Redirect(method = "roar", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private List<LivingEntity> cubism$roarAcrossFaces(Level level, Class<LivingEntity> type, AABB area,
                                                     Predicate<? super LivingEntity> filter) {
        var local = level.getEntitiesOfClass(type, area, filter);
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        var ravager = (Ravager)(Object)this;
        var face = layout.region(ravager.getBlockX(), ravager.getBlockZ());
        return FaceEntityQuery.across(layout, face, area, local, bounds -> level.getEntitiesOfClass(type, bounds, filter));
    }

    @Redirect(method = "strongKnockback", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/monster/Ravager;getX()D"))
    private double cubism$roarSourceX(Ravager source, Entity victim) {
        return cubism$sourceInVictimFrame(source, victim).x;
    }

    @Redirect(method = "strongKnockback", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/monster/Ravager;getZ()D"))
    private double cubism$roarSourceZ(Ravager source, Entity victim) {
        return cubism$sourceInVictimFrame(source, victim).z;
    }

    @Unique
    private static Vec3 cubism$sourceInVictimFrame(Ravager source, Entity victim) {
        var position = source.position();
        return source.level() == victim.level() ? PlanetMobTargeting.inFrame(victim, position) : position;
    }
}
