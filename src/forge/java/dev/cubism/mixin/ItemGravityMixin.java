package dev.cubism.mixin;

import dev.cubism.cube.PlanetGravity;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin({ItemEntity.class, FallingBlockEntity.class})
public abstract class ItemGravityMixin {
    @Redirect(method = "tick", slice = @Slice(from = @At(value = "CONSTANT", args = "doubleValue=-0.04")),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;", ordinal = 0))
    private Vec3 cubism$turnFall(Vec3 velocity, double x, double y, double z) {
        Entity entity = (Entity)(Object)this;
        PlanetLayout layout = PlanetLayouts.of(entity.level());
        return layout == null ? velocity.add(x, y, z) : velocity.add(PlanetGravity.pull(layout, entity.position()).scale(-y));
    }
}
