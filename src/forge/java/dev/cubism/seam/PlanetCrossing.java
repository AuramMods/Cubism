package dev.cubism.seam;

import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.worldgen.FlatPlanetGenerator;
import java.util.ArrayList;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetCrossing {
    private PlanetCrossing() {}

    @SubscribeEvent
    public static void levelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
            || !(level.getChunkSource().getGenerator() instanceof FlatPlanetGenerator generator)) return;

        PlanetLayout layout = generator.layout();
        var crossings = new ArrayList<Crossing>();
        for (Entity entity : level.getAllEntities()) {
            if (entity.isRemoved() || entity.isPassenger()) continue;
            Crossing crossing = crossing(layout, entity);
            if (crossing != null) crossings.add(crossing);
        }
        for (Crossing crossing : crossings) crossing.apply(level, layout);
    }

    private static Crossing crossing(PlanetLayout layout, Entity entity) {
        Face from = layout.region(entity.getBlockX(), entity.getBlockZ());
        if (from == null) return null;
        Vec3 center = layout.toCube(from, entity.position().add(0, entity.getBbHeight() * 0.5, 0));
        Face owner = PlanetLayout.owner(center.x, center.y, center.z);
        double altitude = owner.unrotate(center).y;
        Face to = owner;
        if (from == Face.SPACE) {
            Vec3 stored = layout.toStorage(owner, center);
            if (stored.y > 312 || layout.region(Mth.floor(stored.x), Mth.floor(stored.z)) != owner) return null;
        } else if (altitude > layout.radius() + 256 + 24) {
            to = Face.SPACE;
        } else if (from == owner || altitude - from.unrotate(center).y <= 1) {
            return null;
        }
        return new Crossing(entity, from, to, center);
    }

    private record Crossing(Entity entity, Face from, Face to, Vec3 center) {
        private Vec3 rotate(Vec3 v) {
            return to.unrotate(from.rotate(v));
        }

        private void apply(ServerLevel level, PlanetLayout layout) {
            Vec3 feet = layout.toStorage(to, center).subtract(0, entity.getBbHeight() * 0.5, 0);
            Vec3 velocity = rotate(entity.getDeltaMovement());
            Vec3 look = rotate(entity.getLookAngle());
            Vec3 heading = look.horizontalDistanceSqr() < 1.0E-6 ? rotate(new Vec3(0, -1, 0)) : look;
            float yaw = (float)Math.toDegrees(Math.atan2(-heading.x, heading.z));
            float pitch = (float)Math.toDegrees(Math.asin(Mth.clamp(-look.y, -1, 1)));
            if (entity instanceof Projectile && velocity.lengthSqr() > 1.0E-7) {
                yaw = (float)Math.toDegrees(Math.atan2(velocity.x, velocity.z));
                pitch = (float)Math.toDegrees(Math.atan2(velocity.y, velocity.horizontalDistance()));
            }
            ChunkPos target = new ChunkPos(BlockPos.containing(feet));
            level.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, target, 0, entity.getId());
            level.getChunk(target.x, target.z);
            if (entity.teleportTo(level, feet.x, feet.y, feet.z, Set.of(), yaw, pitch)) {
                entity.setDeltaMovement(velocity);
                entity.hasImpulse = true;
                if (entity instanceof ServerPlayer) entity.hurtMarked = true;
            }
        }
    }
}
