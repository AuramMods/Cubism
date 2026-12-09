package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
        if (from == null) return local;

        var min = layout.toCube(from, new Vec3(box.minX, box.minY, box.minZ));
        var max = layout.toCube(from, new Vec3(box.maxX, box.maxY, box.maxZ));
        List<Entity> result = local;
        for (Face face : Face.values()) {
            if (face == from) continue;
            var area = new AABB(layout.toStorage(face, min), layout.toStorage(face, max));
            // Large coordinates can put a virtual image back in another storage strip.
            for (var other : level.getEntities(player, area)) {
                if (layout.region(other.getBlockX(), other.getBlockZ()) != face || local.contains(other)) continue;
                if (result == local) result = new ArrayList<>(local);
                result.add(other);
            }
        }
        return result;
    }
}
