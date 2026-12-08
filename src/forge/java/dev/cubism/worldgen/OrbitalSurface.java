package dev.cubism.worldgen;

import dev.cubism.cube.PlanetLayout;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import net.minecraft.core.QuartPos;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.Heightmap;

/** A low resolution radial height and biome color for each orbital surface cell. */
public final class OrbitalSurface {
    public static final int SIDE = 16;
    private static final int SIZE = 6 * SIDE * SIDE;
    private final int[] cells;
    private final short[] heightsByCell;

    private OrbitalSurface(int[] cells, short[] heightsByCell) {
        this.cells = cells;
        this.heightsByCell = heightsByCell;
    }

    public static OrbitalSurface sample(ServerLevel level, PlanetLayout layout, int samples, BooleanSupplier closed) {
        var columns = new Columns(level);
        var source = level.getChunkSource();
        var generator = source.getGenerator();
        var random = source.randomState();
        int minimum = level.getMinBuildHeight();
        int stride = SIDE / samples;
        int[] cells = new int[SIZE];
        short[] heightsByCell = new short[SIZE];
        java.util.Arrays.fill(heightsByCell, Short.MIN_VALUE);
        for (var face : PlanetLayout.Face.values()) {
            if (face == PlanetLayout.Face.SPACE) continue;
            for (int i = 0; i < samples; i++) {
                for (int j = 0; j < samples; j++) {
                    if (closed.getAsBoolean()) throw new CancellationException();
                    double u = (2.0 * i + 1) / samples - 1;
                    double v = (2.0 * j + 1) / samples - 1;
                    int radial = layout.radius();
                    int x = 0, z = 0, top = 0;
                    // Resample along the ray where the surface changes the width of its face.
                    for (int pass = 0; pass < 4; pass++) {
                        x = layout.offsetX(face) + Mth.floor(u * radial + 0.5);
                        z = Mth.floor(v * radial + 0.5);
                        top = columns.height(x, z, true);
                        if (top <= minimum) {
                            radial /= 2;
                            continue;
                        }
                        int next = Math.max(0, top - 1 - layout.centerY());
                        if (Math.abs(radial - next) < 2) break;
                        radial = next;
                    }
                    if (top <= minimum) continue;
                    var biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x),
                        QuartPos.fromBlock(top - 1), QuartPos.fromBlock(z), random.sampler()).value();
                    int floor = columns.height(x, z, false);
                    int rgb = floor < top ? biome.getWaterColor() : biome.getGrassColor(x, z);
                    for (int column = i * stride; column < (i + 1) * stride; column++) {
                        for (int row = j * stride; row < (j + 1) * stride; row++) {
                            int n = index(face, column, row);
                            cells[n] = rgb & 0xffffff;
                            heightsByCell[n] = (short)(top - 1 - PlanetLayout.SURFACE_Y);
                        }
                    }
                }
            }
        }
        return new OrbitalSurface(cells, heightsByCell);
    }

    // Read each surveyed chunk once without acquiring tickets or touching live chunks on the worker.
    private static final class Columns {
        private final ServerLevel level;
        private final LevelHeightAccessor heights;
        private final Map<ChunkPos, Optional<SavedHeights>> chunks = new HashMap<>();

        Columns(ServerLevel level) {
            this.level = level;
            heights = LevelHeightAccessor.create(level.getMinBuildHeight(), level.getHeight());
        }

        int height(int x, int z, boolean surface) {
            var pos = new ChunkPos(x >> 4, z >> 4);
            var saved = chunks.computeIfAbsent(pos, this::read);
            if (saved.isPresent()) {
                var map = surface ? saved.get().surface : saved.get().floor;
                return heights.getMinBuildHeight() + map.get((z & 15) * 16 + (x & 15));
            }
            var source = level.getChunkSource();
            return source.getGenerator().getBaseHeight(x, z, surface ? Heightmap.Types.WORLD_SURFACE_WG
                : Heightmap.Types.OCEAN_FLOOR_WG, heights, source.randomState());
        }

        private Optional<SavedHeights> read(ChunkPos pos) {
            return level.getChunkSource().chunkMap.read(pos).join().flatMap(chunk -> {
                if (!"minecraft:full".equals(chunk.getString("Status"))
                    || chunk.getInt("xPos") != pos.x || chunk.getInt("zPos") != pos.z) return Optional.empty();
                var maps = chunk.getCompound("Heightmaps");
                if (!maps.contains("WORLD_SURFACE", Tag.TAG_LONG_ARRAY)
                    || !maps.contains("OCEAN_FLOOR", Tag.TAG_LONG_ARRAY)) return Optional.empty();
                int bits = Mth.ceillog2(heights.getHeight() + 1);
                int perLong = 64 / bits;
                int length = (256 + perLong - 1) / perLong;
                long[] surface = maps.getLongArray("WORLD_SURFACE"), floor = maps.getLongArray("OCEAN_FLOOR");
                if (surface.length != length || floor.length != length) return Optional.empty();
                return Optional.of(new SavedHeights(new SimpleBitStorage(bits, 256, surface),
                    new SimpleBitStorage(bits, 256, floor)));
            });
        }
    }

    private record SavedHeights(SimpleBitStorage surface, SimpleBitStorage floor) {}

    private static int index(PlanetLayout.Face face, int i, int j) {
        return (face.ordinal() * SIDE + i) * SIDE + j;
    }

    public int color(PlanetLayout.Face face, int i, int j) {
        return cells[index(face, i, j)];
    }

    public int height(PlanetLayout.Face face, int i, int j) {
        return heightsByCell[index(face, i, j)];
    }

    public void write(FriendlyByteBuf buf) {
        for (int n = 0; n < SIZE; n++) {
            buf.writeShort(heightsByCell[n]);
            buf.writeMedium(cells[n]);
        }
    }

    public static OrbitalSurface read(FriendlyByteBuf buf) {
        int[] colors = new int[SIZE];
        short[] heights = new short[SIZE];
        for (int n = 0; n < SIZE; n++) {
            heights[n] = buf.readShort();
            colors[n] = buf.readUnsignedMedium();
        }
        return new OrbitalSurface(colors, heights);
    }
}
