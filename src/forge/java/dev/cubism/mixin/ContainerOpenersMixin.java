package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ContainerOpenersCounter.class)
public abstract class ContainerOpenersMixin {
    @Redirect(method = "getOpenCount", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private List<Player> cubism$countAcrossFaces(Level level, EntityTypeTest<Entity, Player> type,
                                                  AABB box, Predicate<? super Player> ownsMenu) {
        var local = level.getEntities(type, box, ownsMenu);
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        var center = box.getCenter();
        var from = layout.region(Mth.floor(center.x), Mth.floor(center.z));
        return FaceEntityQuery.across(layout, from, box, local, area -> level.getEntities(type, area, ownsMenu));
    }
}
