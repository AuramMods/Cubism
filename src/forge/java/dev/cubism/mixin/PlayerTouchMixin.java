package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Player.class)
public abstract class PlayerTouchMixin {
    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> cubism$touchAcrossFaces(Level level, Entity player, AABB box) {
        var local = level.getEntities(player, box);
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        var from = layout.region(player.getBlockX(), player.getBlockZ());
        return FaceEntityQuery.across(layout, from, box, local, area -> level.getEntities(player, area));
    }
}
