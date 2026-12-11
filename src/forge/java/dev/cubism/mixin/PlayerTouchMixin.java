package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.FaceEntityQuery;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;

// Capture the query bounds after default-priority modifiers such as Malum's pickup aura.
@Mixin(value = Player.class, priority = 1100)
public abstract class PlayerTouchMixin {
    @Unique private static final String cubism$touchQuery =
        "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;";
    @Unique private AABB cubism$touchBounds;

    @ModifyArg(method = "aiStep", index = 1, at = @At(value = "INVOKE", target = cubism$touchQuery))
    private AABB cubism$rememberTouchBounds(AABB box) {
        cubism$touchBounds = box;
        return box;
    }

    @ModifyVariable(method = "aiStep", at = @At(value = "STORE", ordinal = 0), ordinal = 0,
        slice = @Slice(from = @At(value = "INVOKE", target = cubism$touchQuery)))
    private List<Entity> cubism$touchAcrossFaces(List<Entity> local) {
        var box = cubism$touchBounds;
        cubism$touchBounds = null;
        var player = (Player) (Object) this;
        var level = player.level();
        var layout = PlanetLayouts.of(level);
        if (layout == null) return local;
        var from = layout.region(player.getBlockX(), player.getBlockZ());
        return FaceEntityQuery.across(layout, from, box, local, area -> level.getEntities(player, area));
    }
}
