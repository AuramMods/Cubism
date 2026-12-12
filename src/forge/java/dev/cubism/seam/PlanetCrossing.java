package dev.cubism.seam;

import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.mixin.PathNavigationAccess;
import dev.cubism.mixin.WallClimberNavigationAccess;
import dev.cubism.network.PlanetLayouts;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetCrossing {
    private static final double TURN_MARGIN = 1;
    private PlanetCrossing() {}

    @SubscribeEvent
    public static void levelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;

        PlanetLayout layout = PlanetLayouts.of(level);
        if (layout == null) return;
        var crossings = new ArrayList<Crossing>();
        for (Entity entity : level.getAllEntities()) {
            if (entity.isRemoved() || entity.isPassenger()) continue;
            Crossing crossing = crossing(level, layout, entity);
            if (crossing != null) crossings.add(crossing);
        }
        for (Crossing crossing : crossings) crossing.apply(level, layout);
    }

    private static @Nullable Crossing crossing(Level level, PlanetLayout layout, Entity entity) {
        Face from = layout.region(entity.getBlockX(), entity.getBlockZ());
        if (from == null) return null;
        Vec3 center = layout.toCube(from, entity.position().add(0, entity.getBbHeight() * 0.5, 0));
        if (entity instanceof AbstractMinecart cart && from != Face.SPACE && level instanceof ServerLevel server) {
            var rail = FoldedRail.landing(server, layout, from, cart);
            if (rail != null) return new Crossing(entity, from, rail.face(), center, rail);
        }
        Face owner = PlanetLayout.owner(center.x, center.y, center.z);
        double altitude = owner.unrotate(center).y;
        Face to = owner;
        if (from == Face.SPACE) {
            Vec3 stored = layout.toStorage(owner, center);
            if (stored.y > 312 || layout.region(Mth.floor(stored.x), Mth.floor(stored.z)) != owner) return null;
        } else if (altitude > layout.atmosphereTop() + 24) {
            to = Face.SPACE;
        } else if (from == owner || altitude - from.unrotate(center).y <= TURN_MARGIN) {
            return null;
        }
        return new Crossing(entity, from, to, center, null);
    }

    private record Crossing(Entity entity, Face from, Face to, Vec3 center, FoldedRail.Landing rail) {
        private Vec3 rotate(Vec3 v) {
            return to.unrotate(from.rotate(v));
        }

        private Motion turn(Entity entity) {
            Vec3 velocity = rotate(entity.getDeltaMovement());
            Vec3 look = rotate(entity.getLookAngle());
            float yaw = to.yawFrom(from, look);
            float pitch = (float)Math.toDegrees(Math.asin(Mth.clamp(-look.y, -1, 1)));
            if (entity instanceof Projectile && velocity.lengthSqr() > 1.0E-7) {
                yaw = (float)Math.toDegrees(Math.atan2(velocity.x, velocity.z));
                pitch = (float)Math.toDegrees(Math.atan2(velocity.y, velocity.horizontalDistance()));
            }
            return new Motion(entity, velocity, yaw, pitch);
        }

        private void apply(ServerLevel level, PlanetLayout layout) {
            Vec3 feet = feet(layout);
            ChunkPos target = new ChunkPos(BlockPos.containing(feet));
            var chunks = level.getChunkSource();
            chunks.addRegionTicket(TicketType.POST_TELEPORT, target, 0, entity.getId());
            // Recompute the crossing from live motion on the next tick while the ticket brings the owner in.
            if (chunks.getChunkNow(target.x, target.z) == null) return;
            feet = landing(level, feet);
            if (feet == null) return;
            Motion root = rail != null ? new Motion(entity, rail.velocity(), rail.yaw(), entity.getXRot()) : turn(entity);
            List<Motion> riders = List.of();
            if (entity.isVehicle()) {
                riders = new ArrayList<>();
                for (Entity passenger : entity.getIndirectPassengers()) riders.add(turn(passenger));
            }
            if (entity.teleportTo(level, feet.x, feet.y, feet.z, Set.of(), root.yaw, root.pitch)) {
                if (entity instanceof Mob mob) {
                    var navigation = mob.getNavigation();
                    navigation.stop();
                    // A queued recomputation would otherwise restore the target in the previous frame.
                    var state = (PathNavigationAccess)navigation;
                    state.cubism$setTargetPos(null);
                    state.cubism$setDelayedRecomputation(false);
                    if (navigation instanceof WallClimberNavigationAccess climber) climber.cubism$setClimbTarget(null);
                }
                root.applyVelocity();
                if (entity instanceof AbstractHurtingProjectile projectile) {
                    Vec3 power = rotate(new Vec3(projectile.xPower, projectile.yPower, projectile.zPower));
                    projectile.xPower = power.x;
                    projectile.yPower = power.y;
                    projectile.zPower = power.z;
                }
                for (Motion rider : riders) rider.turnInSeat(entity);
            }
        }

        private Vec3 feet(PlanetLayout layout) {
            return rail != null ? rail.position() : layout.toStorage(to, center).subtract(0, entity.getBbHeight() * 0.5, 0);
        }

        private @Nullable Vec3 landing(Level level, Vec3 feet) {
            if (rail != null || from == Face.SPACE || to == Face.SPACE || !(entity instanceof LivingEntity living) || entity.noPhysics) return feet;
            if (living.isFallFlying() || living instanceof Player player && player.getAbilities().flying) {
                AABB box = entity.getBoundingBox().move(feet.subtract(entity.position()));
                return level.getBlockCollisions(entity, box).iterator().hasNext() ? null : feet;
            }
            return standingFeet(level, living, feet);
        }
    }

    public static @Nullable Vec3 groundTurnWaypoint(Mob mob, Vec3 approach, PlanetInteraction.Target target) {
        var layout = target.layout();
        var from = target.from();
        var to = target.to();
        Vec3 outward = from.unrotate(to.rotate(new Vec3(0, 1, 0)));
        if (outward.y != 0) return null;

        double halfHeight = mob.getBbHeight() * 0.5;
        var center = layout.toCube(from, approach.add(0, halfHeight, 0));
        if (PlanetLayout.owner(center.x, center.y, center.z) != from) return null;

        // Leave enough room for vanilla's waypoint tolerance before it advances the path.
        double tolerance = Math.max(0.75, mob.getBbWidth() * 0.5);
        double gap = from.unrotate(center).y - to.unrotate(center).y;
        int steps = Mth.floor(gap + TURN_MARGIN + tolerance) + 1;
        if (steps > Mth.ceil(halfHeight + TURN_MARGIN + tolerance) + 2) return null;

        var level = mob.level();
        var delta = outward.scale(steps);
        var approachBox = mob.getBoundingBox().move(approach.subtract(mob.position()));
        if (!level.noCollision(mob, approachBox.expandTowards(delta))) return null;

        var crossed = center.add(from.rotate(delta));
        if (PlanetLayout.owner(crossed.x, crossed.y, crossed.z) != to) return null;
        var feet = layout.toStorage(to, crossed).subtract(0, halfHeight, 0);
        // Falling below the old floor carries the mob inward along the receiving face.
        var inward = to.unrotate(from.rotate(new Vec3(0, -1, 0)));
        int fall = mob.getMaxFallDistance();
        for (int drop = 0; drop <= Math.min(steps, fall); drop++) {
            var possibleFeet = feet.add(inward.scale(drop));
            var pos = BlockPos.containing(possibleFeet);
            if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) continue;
            var landing = standingFeet(level, mob, possibleFeet);
            if (landing == null) continue;
            var landingBox = mob.getBoundingBox().move(landing.subtract(mob.position()));
            if (level.getBlockCollisions(mob, landingBox.expandTowards(0, -fall, 0)).iterator().hasNext()) {
                return approach.add(delta);
            }
        }
        return null;
    }

    public static @Nullable PlayerTurn playerTurn(PlanetLayout layout, Player player) {
        if (!player.isAlive() || player.isSleeping() || player.isPassenger() || player.isVehicle() || player.isSpectator()
            || player.noPhysics) return null;
        var level = player.level();
        var crossing = crossing(level, layout, player);
        if (crossing == null || crossing.from == Face.SPACE || crossing.to == Face.SPACE) return null;
        Vec3 feet = crossing.feet(layout);
        var block = BlockPos.containing(feet);
        if (!level.getWorldBorder().isWithinBounds(block)) return null;
        var chunk = new ChunkPos(block);
        // Only the server's ordinary crossing path may issue a ticket for an unloaded destination.
        if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null) return null;
        feet = crossing.landing(level, feet);
        return feet == null ? null : new PlayerTurn(layout, crossing.from, crossing.to, feet, crossing.turn(player));
    }

    public static final class PlayerTurn {
        private final PlanetLayout layout;
        private final Face from;
        private final Face to;
        private final Vec3 feet;
        private final Motion motion;

        private PlayerTurn(PlanetLayout layout, Face from, Face to, Vec3 feet, Motion motion) {
            this.layout = layout;
            this.from = from;
            this.to = to;
            this.feet = feet;
            this.motion = motion;
        }

        public void apply(boolean interpolate) {
            var player = (Player)motion.entity;
            if (interpolate) {
                Vec3 previous = history(player, player.xo, player.yo, player.zo);
                Vec3 previousTick = history(player, player.xOld, player.yOld, player.zOld);
                player.setPos(feet);
                player.setYRot(motion.yaw);
                player.setXRot(motion.pitch);
                player.yRotO = motion.yaw;
                player.xRotO = motion.pitch;
                player.xo = previous.x;
                player.yo = previous.y;
                player.zo = previous.z;
                player.xOld = previousTick.x;
                player.yOld = previousTick.y;
                player.zOld = previousTick.z;
            } else {
                player.moveTo(feet.x, feet.y, feet.z, motion.yaw, motion.pitch);
            }
            player.setYHeadRot(motion.yaw);
            player.setOnGround(false);
            player.setDeltaMovement(motion.velocity);
            player.hasImpulse = true;
        }

        private Vec3 history(Player player, double x, double y, double z) {
            if (layout.region(Mth.floor(x), Mth.floor(z)) != from) return feet;
            double halfHeight = player.getBbHeight() * 0.5;
            return layout.toStorage(to, layout.toCube(from, new Vec3(x, y + halfHeight, z))).subtract(0, halfHeight, 0);
        }
    }

    private static @Nullable Vec3 standingFeet(Level level, LivingEntity entity, Vec3 feet) {
        AABB box = entity.getBoundingBox().move(feet.subtract(entity.position()));
        // The body's center stays put during a turn, so its feet can enter a step in the new frame.
        double step = 0;
        for (var shape : level.getBlockCollisions(entity, box)) {
            for (AABB part : shape.toAabbs()) {
                if (part.intersects(box)) step = Math.max(step, part.maxY - box.minY);
            }
        }
        if (step == 0) return feet;
        // A tall body can reach the floor with its side before its rotated feet clear it.
        double turnAllowance = (entity.getBbHeight() - entity.getBbWidth()) * 0.5;
        if (step > Math.max(entity.maxUpStep(), turnAllowance) + 1.0E-6
                || level.getBlockCollisions(entity, box.move(0, step, 0)).iterator().hasNext()) return null;
        return feet.add(0, step, 0);
    }

    private record Motion(Entity entity, Vec3 velocity, float yaw, float pitch) {
        private void applyVelocity() {
            entity.setDeltaMovement(velocity);
            entity.hasImpulse = true;
            if (entity instanceof ServerPlayer) entity.hurtMarked = true;
        }

        private void turnInSeat(Entity vehicle) {
            // Vanilla already moved the whole passenger tree into its seats. ServerPlayer.teleportTo would dismount it.
            if (entity instanceof ServerPlayer player) {
                player.connection.send(new ClientboundMoveVehiclePacket(vehicle));
                player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, pitch);
            } else {
                entity.setYRot(yaw);
                entity.setXRot(pitch);
            }
            entity.setYHeadRot(yaw);
            applyVelocity();
        }
    }
}
