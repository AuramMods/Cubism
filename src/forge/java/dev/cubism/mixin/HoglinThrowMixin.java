package dev.cubism.mixin;

import dev.cubism.seam.PlanetMobTargeting;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(HoglinBase.class)
public interface HoglinThrowMixin {
    /**
     * @author cyberpwn
     * @reason Mixin 0.8.5 cannot inject into the static interface helper shared by hoglins and zoglins.
     * The horizontal throw uses the attacker's position in the victim's frame.
     */
    @Overwrite
    static void throwTarget(LivingEntity attacker, LivingEntity victim) {
        double strength = attacker.getAttributeValue(Attributes.ATTACK_KNOCKBACK)
            - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (strength <= 0.0) return;

        Vec3 source = attacker.level() == victim.level()
            ? PlanetMobTargeting.inFrame(victim, attacker.position()) : attacker.position();
        var random = attacker.level().random;
        float angle = random.nextInt(21) - 10;
        double horizontal = strength * (random.nextFloat() * 0.5F + 0.2F);
        Vec3 push = new Vec3(victim.getX() - source.x, 0, victim.getZ() - source.z)
            .normalize().scale(horizontal).yRot(angle);
        double lift = strength * random.nextFloat() * 0.5D;
        victim.push(push.x, lift, push.z);
        victim.hurtMarked = true;
    }
}
