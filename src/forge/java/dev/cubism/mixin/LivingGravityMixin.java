package dev.cubism.mixin;

import dev.cubism.cube.PlanetGravity;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingGravityMixin {
    @Inject(method = "handleRelativeFrictionAndCalculateMovement", at = @At("RETURN"), cancellable = true)
    private void cubism$turnGravity(Vec3 input, float friction, CallbackInfoReturnable<Vec3> result) {
        LivingEntity entity = (LivingEntity)(Object)this;
        PlanetLayout layout = PlanetLayouts.of(entity.level());
        if (layout == null || entity.onGround() || entity.isNoGravity() || entity.hasEffect(MobEffects.LEVITATION)
            || entity instanceof Player player && player.getAbilities().flying) return;
        if (entity.level().isClientSide && !entity.level().hasChunkAt(entity.getOnPos())) return;
        // travel subtracts the Forge gravity attribute immediately after this method returns.
        Vec3 pull = PlanetGravity.pull(layout, entity.position());
        double gravity = entity.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get());
        result.setReturnValue(result.getReturnValue().add(pull.x * gravity, (pull.y + 1) * gravity, pull.z * gravity));
    }
}
