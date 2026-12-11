package dev.cubism.seam;

import dev.cubism.network.PlanetLayouts;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public final class PlanetMobTargeting {
    private PlanetMobTargeting() {}

    public static Vec3 inFrame(Entity observer, Vec3 point) {
        var layout = PlanetLayouts.of(observer.level());
        return layout == null ? point : layout.inFrame(layout.region(observer.getBlockX(), observer.getBlockZ()), point);
    }

    public static boolean acrossFold(Entity observer, Entity target) {
        if (observer.level() != target.level()) return false;
        var position = target.position();
        return inFrame(observer, position) != position;
    }

    public static BlockPos blockInFrame(Entity observer, Entity target) {
        if (observer.level() != target.level()) return target.blockPosition();
        var position = target.position();
        var local = inFrame(observer, position);
        return local == position ? target.blockPosition() : BlockPos.containing(local);
    }

    public static double distanceToSqr(Entity observer, Entity target) {
        if (observer.level() != target.level()) return observer.distanceToSqr(target);
        var position = target.position();
        var local = inFrame(observer, position);
        return local == position ? observer.distanceToSqr(target) : observer.distanceToSqr(local);
    }

    public static void attackKnockback(LivingEntity attacker, LivingEntity receiver, double strength, double x, double z) {
        var frame = receiver.level() == attacker.level()
            ? PlanetInteraction.frameChange(attacker.level(), attacker.blockPosition(), receiver.blockPosition()) : null;
        if (frame != null) {
            // Vanilla applies horizontal knockback in the receiver's local frame.
            var direction = frame.direction(new Vec3(x, 0, z));
            x = direction.x;
            z = direction.z;
        }
        receiver.knockback(strength, x, z);
    }

    public static @Nullable Vec3 foldedArrowAim(LivingEntity shooter, LivingEntity target, Projectile arrow) {
        if (shooter.level() != target.level()) return null;
        var aim = new Vec3(target.getX(), target.getY(1.0 / 3.0), target.getZ());
        var local = inFrame(shooter, aim);
        if (local == aim) return null;

        double x = local.x - shooter.getX();
        double z = local.z - shooter.getZ();
        double y = local.y - arrow.getY() + Math.sqrt(x * x + z * z) * (double)0.2F;
        return new Vec3(x, y, z);
    }
}
