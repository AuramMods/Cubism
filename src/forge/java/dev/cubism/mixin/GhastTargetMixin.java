package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ghast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Ghast.class)
public abstract class GhastTargetMixin {
    @ModifyArg(method = "registerGoals", index = 5, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/ai/goal/target/NearestAttackableTargetGoal;<init>(Lnet/minecraft/world/entity/Mob;Ljava/lang/Class;IZZLjava/util/function/Predicate;)V"))
    private Predicate<LivingEntity> cubism$measureTargetHeight(Predicate<LivingEntity> original) {
        Ghast ghast = (Ghast)(Object)this;
        return target -> {
            var position = target.position();
            var local = PlanetMobTargeting.inFrame(ghast, position);
            return local == position ? original.test(target) : Math.abs(local.y - ghast.getY()) <= 4.0D;
        };
    }
}
