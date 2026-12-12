package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Pillager.class, Piglin.class})
public abstract class CrossbowAimMixin {
    @Inject(method = "shootCrossbowProjectile(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/projectile/Projectile;F)V",
        at = @At("HEAD"), cancellable = true)
    private void cubism$shootCrossbowAcrossFold(LivingEntity target, ItemStack weapon, Projectile projectile,
                                               float angle, CallbackInfo callback) {
        var shooter = (LivingEntity)(Object)this;
        var aim = PlanetMobTargeting.foldedArrowAim(shooter, target, projectile);
        if (aim == null) return;
        var direction = ((CrossbowAttackMob)this).getProjectileShotVector(shooter, aim, angle);
        projectile.shoot(direction.x(), direction.y(), direction.z(), 1.6F,
            14 - shooter.level().getDifficulty().getId() * 4);
        shooter.playSound(SoundEvents.CROSSBOW_SHOOT, 1.0F, 1.0F / (shooter.getRandom().nextFloat() * 0.4F + 0.8F));
        callback.cancel();
    }
}
