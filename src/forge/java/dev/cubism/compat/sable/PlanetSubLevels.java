package dev.cubism.compat.sable;

import dev.cubism.cube.PlanetGravity;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import static dev.cubism.compat.sable.SubLevelFrame.face;
import static dev.cubism.compat.sable.SubLevelFrame.point;
import static dev.cubism.compat.sable.SubLevelFrame.vector;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.forge.event.ForgeSablePostPhysicsTickEvent;
import dev.ryanhcode.sable.forge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.ryanhcode.sable.sublevel.system.ticket.PhysicsChunkTicketManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import org.joml.Quaterniond;
import org.joml.Vector3d;

public final class PlanetSubLevels {
    private static final TicketType<UUID> HANDOFF = TicketType.create("cubism_sublevel_handoff", UUID::compareTo, 40);

    private PlanetSubLevels() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(PlanetSubLevels::beforePhysics);
        MinecraftForge.EVENT_BUS.addListener(PlanetSubLevels::afterPhysics);
    }

    public static boolean contains(Level level, BlockPos pos) {
        return Sable.HELPER.getContaining(level, pos) != null;
    }

    private static void beforePhysics(ForgeSablePrePhysicsTickEvent event) {
        var system = event.getPhysicsSystem();
        var level = system.getLevel();
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        var gravity = DimensionPhysicsData.getGravity(level);
        var pipeline = system.getPipeline();
        for (var body : SubLevelContainer.getContainer(level).getAllSubLevels()) {
            if (body.isRemoved()) continue;
            var position = point(body.logicalPose().position());
            var from = face(layout, position.x, position.z);
            if (from == null) continue;
            var pull = PlanetGravity.pull(layout, position);
            var correction = pull.add(0, 1, 0).scale(-gravity.y() * event.getTimeStep());
            if (correction.lengthSqr() > 1.0E-12) {
                pipeline.addLinearAndAngularVelocity(body, vector(correction), new Vector3d());
            }

            var velocity = point(pipeline.getLinearVelocity(body, new Vector3d()));
            double distance = velocity.length() * 0.5;
            var prediction = velocity.scale(distance > PhysicsChunkTicketManager.MAX_PREDICTION_DISTANCE
                ? PhysicsChunkTicketManager.MAX_PREDICTION_DISTANCE / velocity.length() : 0.5);
            var to = destination(layout, from, position.add(prediction));
            if (to != from) {
                var frame = new SubLevelFrame(layout, from, to);
                terrain(system, body, frame, prediction, false);
            }
        }
    }

    private static void afterPhysics(ForgeSablePostPhysicsTickEvent event) {
        var system = event.getPhysicsSystem();
        var level = system.getLevel();
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        var visited = new HashSet<ServerSubLevel>();
        for (var body : SubLevelContainer.getContainer(level).getAllSubLevels()) {
            if (body.isRemoved() || visited.contains(body)) continue;
            var position = point(body.logicalPose().position());
            var from = face(layout, position.x, position.z);
            if (from == null || destination(layout, from, position) == from) continue;

            // Move linked bodies in one frame so their native constraints keep the same anchors.
            var linked = new ArrayList<ServerSubLevel>();
            var center = Vec3.ZERO;
            for (var member : SubLevelHelper.getConnectedChain(body)) {
                if (!(member instanceof ServerSubLevel ship) || ship.isRemoved()) continue;
                linked.add(ship);
                center = center.add(point(ship.logicalPose().position()));
            }
            visited.addAll(linked);
            var to = destination(layout, from, center.scale(1.0 / linked.size()));
            if (from == to) continue;
            var frame = new SubLevelFrame(layout, from, to);
            boolean ready = true;
            for (var ship : linked) ready &= terrain(system, ship, frame, Vec3.ZERO, true);
            if (!ready) continue;
            var rotation = frame.rotation();
            for (var ship : linked) turn(system, ship, frame, rotation);
        }
    }

    private static boolean terrain(SubLevelPhysicsSystem system, ServerSubLevel body, SubLevelFrame frame,
            Vec3 prediction, boolean loadSections) {
        var level = system.getLevel();
        var bounds = body.getPlot().getBoundingBox();
        var world = new BoundingBox3d(bounds.minX(), bounds.minY(), bounds.minZ(),
            bounds.maxX() + 1.0, bounds.maxY() + 1.0, bounds.maxZ() + 1.0);
        world.transform(body.logicalPose(), world);
        var first = frame.position(new Vec3(world.minX(), world.minY(), world.minZ()));
        var last = frame.position(new Vec3(world.maxX(), world.maxY(), world.maxZ()));
        var swept = new AABB(first, last).expandTowards(frame.direction(prediction)).inflate(1);
        int minY = Math.max(level.getMinSection(), Mth.floor(swept.minY) >> 4);
        int maxY = Math.min(level.getMaxSection() - 1, Mth.floor(swept.maxY) >> 4);
        var chunks = level.getChunkSource();
        boolean ready = true;
        for (int x = Mth.floor(swept.minX) >> 4; x <= Mth.floor(swept.maxX) >> 4; x++) {
            for (int z = Mth.floor(swept.minZ) >> 4; z <= Mth.floor(swept.maxZ) >> 4; z++) {
                chunks.addRegionTicket(HANDOFF, new ChunkPos(x, z), 2, body.getUniqueId());
                if (!loadSections) continue;
                var chunk = chunks.getChunkNow(x, z);
                if (chunk == null || !PhysicsChunkTicketManager.isChunkLoadedEnough(level, x, z)) {
                    ready = false;
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    system.getTicketManager().addSectionIfNotTracked(level,
                        chunk.getSection(y - level.getMinSection()), SectionPos.of(x, y, z), system.getPipeline());
                }
            }
        }
        return ready;
    }

    private static void turn(SubLevelPhysicsSystem system, ServerSubLevel body, SubLevelFrame frame, Quaterniond rotation) {
        var pipeline = system.getPipeline();
        var pose = body.logicalPose();
        var velocity = rotation.transform(pipeline.getLinearVelocity(body, new Vector3d()));
        var spin = rotation.transform(pipeline.getAngularVelocity(body, new Vector3d()));
        pipeline.teleport(body, vector(frame.position(point(pose.position()))), new Quaterniond(rotation).mul(pose.orientation()));
        pipeline.resetVelocity(body);
        pipeline.addLinearAndAngularVelocity(body, velocity, spin);

        // Sable derives velocity from these two poses between game ticks.
        var previous = (Pose3d) body.lastPose();
        previous.position().set(vector(frame.position(point(previous.position()))));
        previous.orientation().premul(rotation);
        system.updatePose(body);
        body.updateBoundingBox();
        body.forceUpdateGlobalBounds();
    }

    private static Face destination(PlanetLayout layout, Face from, Vec3 position) {
        var cube = layout.toCube(from, position);
        var owner = PlanetLayout.owner(cube.x, cube.y, cube.z);
        double altitude = owner.unrotate(cube).y;
        if (from == Face.SPACE) {
            var stored = layout.toStorage(owner, cube);
            return stored.y <= 312 && face(layout, stored.x, stored.z) == owner ? owner : from;
        }
        if (altitude > layout.atmosphereTop() + 24) return Face.SPACE;
        return altitude - from.unrotate(cube).y > 1 ? owner : from;
    }

}
