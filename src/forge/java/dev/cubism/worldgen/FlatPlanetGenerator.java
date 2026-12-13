package dev.cubism.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class FlatPlanetGenerator extends FlatLevelSource implements PlanetGenerator {
    public static final Codec<FlatPlanetGenerator> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        FlatLevelGeneratorSettings.CODEC.fieldOf("settings").forGetter(FlatPlanetGenerator::settings),
        LAYOUT.forGetter(FlatPlanetGenerator::layout),
        SPAWN_FACE.forGetter(FlatPlanetGenerator::spawnFace),
        FOLD_JIGSAWS.forGetter(FlatPlanetGenerator::foldJigsaws)
    ).apply(instance, FlatPlanetGenerator::new));

    private final FlatLevelGeneratorSettings settings;
    private final PlanetLayout layout;
    private final Face spawnFace;
    private final boolean foldJigsaws;
    private final List<BlockState> layers;

    public FlatPlanetGenerator(FlatLevelGeneratorSettings settings, int diameterChunks) {
        this(settings, new PlanetLayout(diameterChunks), Face.UP, false);
    }

    FlatPlanetGenerator(FlatLevelGeneratorSettings settings, PlanetLayout layout, Face spawnFace, boolean foldJigsaws) {
        super(decorationSettings(settings));
        this.settings = settings;
        layers = List.copyOf(settings.getLayers());
        this.layout = layout;
        this.spawnFace = spawnFace;
        this.foldJigsaws = foldJigsaws;
    }

    private static FlatLevelGeneratorSettings decorationSettings(FlatLevelGeneratorSettings original) {
        // Preserve the biome features and lake choices. The folded terrain fill already owns every layer.
        var copy = original.withBiomeAndLayers(List.of(), original.structureOverrides(), original.getBiome());
        if (original.getLayers().stream().allMatch(BlockState::isAir)) copy.updateLayers();
        return copy;
    }

    @Override
    public FlatLevelGeneratorSettings settings() {
        return settings;
    }

    public Face spawnFace() {
        return spawnFace;
    }

    public PlanetLayout layout() {
        return layout;
    }

    @Override
    public boolean foldJigsaws() {
        return foldJigsaws;
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    private int layerBase() {
        return PlanetLayout.SURFACE_Y + 1 - layers.size();
    }

    @Override
    public CompletableFuture<ChunkAccess> createBiomes(Executor executor, RandomState random, Blender blender,
                                                        StructureManager structures, ChunkAccess chunk) {
        if (emptyRegion(chunk.getPos())) return fillVoidBiomes(random, structures, chunk);
        return super.createBiomes(executor, random, blender, structures, chunk);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random,
                                                        StructureManager structures, ChunkAccess chunk) {
        int base = layerBase();
        int top = Math.min(PlanetLayout.SURFACE_Y, chunk.getMaxBuildHeight() - 1);
        var ocean = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        var surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        var pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = chunk.getPos().getBlockX(x);
                int worldZ = chunk.getPos().getBlockZ(z);
                int floor = Math.max(layout.firstOwnedY(worldX, worldZ), Math.max(chunk.getMinBuildHeight(), base));
                for (int y = floor; y <= top; y++) {
                    BlockState state = layers.get(y - base);
                    if (state == null || state.isAir()) continue;
                    chunk.setBlockState(pos.set(worldX, y, worldZ), state, false);
                    ocean.update(x, y, z, state);
                    surface.update(x, y, z, state);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor heights, RandomState random) {
        int min = heights.getMinBuildHeight();
        BlockState[] states = new BlockState[heights.getHeight()];
        Arrays.fill(states, Blocks.AIR.defaultBlockState());
        int base = layerBase();
        for (int y = Math.max(Math.max(min, base), layout.firstOwnedY(x, z));
             y < heights.getMaxBuildHeight() && y <= PlanetLayout.SURFACE_Y; y++) {
            BlockState state = layers.get(y - base);
            if (state != null) states[y - min] = state;
        }
        return new NoiseColumn(min, states);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor heights, RandomState random) {
        int floor = Math.max(layout.firstOwnedY(x, z), Math.max(layerBase(), heights.getMinBuildHeight()));
        for (int y = Math.min(PlanetLayout.SURFACE_Y, heights.getMaxBuildHeight() - 1); y >= floor; y--) {
            BlockState state = layers.get(y - layerBase());
            if (state != null && type.isOpaque().test(state)) return y + 1;
        }
        return heights.getMinBuildHeight();
    }

    @Override
    public void createStructures(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager structures,
                                 ChunkAccess chunk, StructureTemplateManager templates) {
        PlanetJigsawFolds.createStarts(this, registries, state, structures, chunk, templates, super::createStructures);
    }

    @Override
    public boolean containsStart(StructureStart start, ChunkAccess chunk, RandomState random) {
        if (!(start.getStructure() instanceof DesertPyramidStructure)) return PlanetGenerator.super.containsStart(start, chunk, random);
        var box = start.getBoundingBox();
        // Vanilla lowers the entrance by up to two blocks and builds the burial chamber fourteen blocks below it.
        int ground = getBaseHeight(box.minX(), box.minZ(), Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, chunk, random);
        return contains(box, ground - 2 - 14);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        if (!intersectsWedge(chunk)) return;
        super.applyBiomeDecoration(level, chunk, structures);
        if (layout.mirrorSource().isPresent() && chunk.getPos().equals(arrivalChunk())) {
            placeWaterLanding(level, PlanetLayout.SURFACE_Y + 1, Blocks.OAK_PLANKS.defaultBlockState());
        }
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor heights) {
        return PlanetLayout.SURFACE_Y + 1;
    }
}
