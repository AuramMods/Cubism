package dev.cubism.tracking;

import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ChunkMap;
import org.apache.commons.lang3.mutable.MutableObject;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class FaceChunkTickets {
    private static final TicketType<UUID> SIMULATION = TicketType.create("cubism_face_simulation", UUID::compareTo);
    private static final Map<ServerLevel, Map<UUID, Window>> levels = new IdentityHashMap<>();

    private static final TicketType<UUID> VIEW = TicketType.create("cubism_face_view", UUID::compareTo);
    private static final Map<ServerLevel, Map<UUID, LongSet>> views = new IdentityHashMap<>();

    public interface Tracking {
        LongSet cubism$takeDepartures(ServerPlayer player);
        void cubism$track(ServerPlayer player, ChunkPos pos, MutableObject<ClientboundLevelChunkWithLightPacket> packet,
                          boolean before, boolean after);
    }

    public static Map<UUID, LongSet> views(ServerLevel level) {
        return views.getOrDefault(level, Map.of());
    }

    public static boolean simulatesNeighbor(ServerLevel level, ServerPlayer player, long chunk) {
        var windows = levels.get(level);
        var window = windows == null ? null : windows.get(player.getUUID());
        return window != null && window.chunks.contains(chunk) && window.section.equals(SectionPos.of(player));
    }

    private record Window(SectionPos section, int radius, int viewRadius, LongSet chunks) {}
    private FaceChunkTickets() {}

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        PlanetLayout layout = PlanetLayouts.of(level);
        if (layout == null) return;
        var players = levels.computeIfAbsent(level, unused -> new HashMap<>());
        int radius = level.getServer().getPlayerList().getSimulationDistance();
        int viewRadius = level.getServer().getPlayerList().getViewDistance();
        var visible = views.computeIfAbsent(level, unused -> new HashMap<>());
        for (ServerPlayer player : level.players()) {
            var section = SectionPos.of(player);
            var previous = players.get(player.getUUID());
            var tracking = (Tracking)level.getChunkSource().chunkMap;
            var departing = tracking.cubism$takeDepartures(player);
            if (departing.isEmpty() && previous != null && previous.section.equals(section) && previous.radius == radius && previous.viewRadius == viewRadius) continue;
            var chunks = nearby(layout, section.center(), radius, level.getMaxBuildHeight());
            var prior = previous == null ? LongSet.of() : previous.chunks;
            for (long key : chunks) {
                if (!prior.contains(key)) level.getChunkSource().addRegionTicket(SIMULATION, new ChunkPos(key), 2, player.getUUID());
            }
            for (long key : prior) {
                if (!chunks.contains(key)) level.getChunkSource().removeRegionTicket(SIMULATION, new ChunkPos(key), 2, player.getUUID());
            }
            var neighbors = nearby(layout, section.center(), viewRadius, level.getMaxBuildHeight());
            neighbors.removeIf((long key) -> ChunkMap.isChunkInRange(ChunkPos.getX(key), ChunkPos.getZ(key),
                section.x(), section.z(), viewRadius));
            var old = visible.getOrDefault(player.getUUID(), LongSet.of());
            // Remove membership before invoking the same unwatch path as a vanilla range change.
            visible.remove(player.getUUID());
            for (long key : old) {
                if (neighbors.contains(key)) continue;
                var pos = new ChunkPos(key);
                level.getChunkSource().removeRegionTicket(VIEW, pos, 2, player.getUUID());
                if (!departing.contains(key) && !ChunkMap.isChunkInRange(pos.x, pos.z, section.x(), section.z(), viewRadius))
                    tracking.cubism$track(player, pos, new MutableObject<>(), true, false);
            }
            for (long key : neighbors) {
                if (old.contains(key)) continue;
                var pos = new ChunkPos(key);
                level.getChunkSource().addRegionTicket(VIEW, pos, 2, player.getUUID());
                if (!departing.contains(key)) tracking.cubism$track(player, pos, new MutableObject<>(), false, true);
            }
            for (long key : departing) {
                var pos = new ChunkPos(key);
                if (!neighbors.contains(key) && !ChunkMap.isChunkInRange(pos.x, pos.z, section.x(), section.z(), viewRadius))
                    tracking.cubism$track(player, pos, new MutableObject<>(), true, false);
            }
            visible.put(player.getUUID(), neighbors);
            players.put(player.getUUID(), new Window(section, radius, viewRadius, chunks));
        }
        var it = players.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (level.getPlayerByUUID(entry.getKey()) != null) continue;
            for (long key : entry.getValue().chunks) {
                level.getChunkSource().removeRegionTicket(SIMULATION, new ChunkPos(key), 2, entry.getKey());
            }
            var oldView = visible.remove(entry.getKey());
            if (oldView != null) for (long key : oldView)
                level.getChunkSource().removeRegionTicket(VIEW, new ChunkPos(key), 2, entry.getKey());
            it.remove();
        }
    }

    static LongSet nearby(PlanetLayout layout, net.minecraft.core.BlockPos center, int distance, int maxY) {
        var result = new LongOpenHashSet();
        Face source = layout.region(center.getX(), center.getZ());
        if (source == null) return result;
        Vec3 cube = layout.toCube(source, Vec3.atCenterOf(center));
        int half = layout.spacing() / 2;
        // The center stays fixed for a section; include its full extent on each axis.
        int reach = distance * 16 + 8;
        for (Face face : Face.values()) {
            if (face == source || face == Face.SPACE) continue;
            Vec3 viewer = layout.toStorage(face, cube);
            int offset = layout.offsetX(face);
            int minX = Math.max(offset - half, Mth.floor(viewer.x) - reach) >> 4;
            int maxX = Math.min(offset + half - 1, Mth.floor(viewer.x) + reach) >> 4;
            int minZ = Math.max(-half, Mth.floor(viewer.z) - reach) >> 4;
            int maxZ = Math.min(half - 1, Mth.floor(viewer.z) + reach) >> 4;
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    int midX = (x << 4) + 8;
                    int midZ = (z << 4) + 8;
                    int floor = layout.centerY() + Math.max(Math.abs(midX - offset), Math.abs(midZ)) - 8;
                    if (floor >= maxY) continue;
                    double dy = Math.max(0, Math.max(floor - viewer.y, viewer.y - maxY));
                    double dx = Math.max(0, Math.abs(viewer.x - midX) - 8);
                    double dz = Math.max(0, Math.abs(viewer.z - midZ) - 8);
                    if (dx * dx + dy * dy + dz * dz <= (double)reach * reach) result.add(ChunkPos.asLong(x, z));
                }
            }
        }
        return result;
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            levels.remove(level);
            views.remove(level);
        }
    }
}
