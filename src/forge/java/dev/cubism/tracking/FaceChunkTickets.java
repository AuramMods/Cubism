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

    private record Window(SectionPos section, int radius, LongSet chunks) {}
    private FaceChunkTickets() {}

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        PlanetLayout layout = PlanetLayouts.of(level);
        if (layout == null) return;
        var players = levels.computeIfAbsent(level, unused -> new HashMap<>());
        int radius = level.getServer().getPlayerList().getSimulationDistance();
        for (ServerPlayer player : level.players()) {
            var section = SectionPos.of(player);
            var previous = players.get(player.getUUID());
            if (previous != null && previous.section.equals(section) && previous.radius == radius) continue;
            var chunks = nearby(layout, section.center(), radius, level.getMaxBuildHeight());
            var prior = previous == null ? LongSet.of() : previous.chunks;
            for (long key : chunks) {
                if (!prior.contains(key)) level.getChunkSource().addRegionTicket(SIMULATION, new ChunkPos(key), 2, player.getUUID());
            }
            for (long key : prior) {
                if (!chunks.contains(key)) level.getChunkSource().removeRegionTicket(SIMULATION, new ChunkPos(key), 2, player.getUUID());
            }
            players.put(player.getUUID(), new Window(section, radius, chunks));
        }
        var it = players.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (level.getPlayerByUUID(entry.getKey()) != null) continue;
            for (long key : entry.getValue().chunks) {
                level.getChunkSource().removeRegionTicket(SIMULATION, new ChunkPos(key), 2, entry.getKey());
            }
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
        if (event.getLevel() instanceof ServerLevel level) levels.remove(level);
    }
}
