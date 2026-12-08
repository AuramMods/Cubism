package dev.cubism.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.cubism.cube.PlanetLayout;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class NoisePlanetGenerator extends NoiseBasedChunkGenerator implements PlanetGenerator {
    public static final Codec<NoisePlanetGenerator> CODEC = codec(false);
    public static final Codec<NoisePlanetGenerator> FOLDED_CODEC = codec(true);

    private static Codec<NoisePlanetGenerator> codec(boolean folded) {
        return RecordCodecBuilder.create(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(NoisePlanetGenerator::getBiomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoisePlanetGenerator::generatorSettings),
            Codec.intRange(7, 62500).fieldOf("diameter_chunks").forGetter(g -> g.layout.diameterChunks()),
            RegistryCodecs.homogeneousList(Registries.STRUCTURE_SET).optionalFieldOf("structure_overrides").forGetter(g -> g.structures),
            BlockState.CODEC.optionalFieldOf("water_landing_block").forGetter(g -> g.waterLanding),
            Codec.intRange(2, 512).optionalFieldOf("core_depth").forGetter(g -> g.coreDepth),
            Codec.intRange(1, 511).optionalFieldOf("deepslate_depth").forGetter(g -> g.deepslateDepth)
        ).apply(instance, (biomes, settings, size, structures, landing, core, deepslate) -> new NoisePlanetGenerator(biomes, settings, size, folded, structures, landing, core, deepslate)));
    }

    private final PlanetLayout layout;
    private final boolean folded;
    private final Optional<HolderSet<StructureSet>> structures;
    private final Optional<BlockState> waterLanding;
    private final Optional<Integer> coreDepth;
    private final Optional<Integer> deepslateDepth;
    private final PlanetLayers layers;
    private final int coreTop;

    private NoisePlanetGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings, int diameterChunks, boolean folded,
                                 Optional<HolderSet<StructureSet>> structures, Optional<BlockState> waterLanding, Optional<Integer> coreDepth,
                                 Optional<Integer> deepslateDepth) {
        super(biomes, settings);
        layout = new PlanetLayout(diameterChunks);
        this.folded = folded;
        this.structures = structures;
        this.waterLanding = waterLanding;
        this.coreDepth = coreDepth;
        this.deepslateDepth = deepslateDepth;
        int effectiveCore = Math.min(layout.radius() - 1, coreDepth.orElse(128));
        layers = deepslateDepth.map(depth -> new PlanetLayers(Math.min(depth, effectiveCore - 1), effectiveCore)).orElse(null);
        coreTop = coreDepth.isPresent() || layers != null ? PlanetLayout.SURFACE_Y - effectiveCore : Integer.MIN_VALUE;
    }

    public PlanetLayers layers() {
        return layers;
    }

    public Holder<NoiseGeneratorSettings> randomSettings() {
        var settings = generatorSettings();
        return folded ? Holder.direct(PlanetDensity.fold(settings.value(), layout, layers)) : settings;
    }

    @Override
    public PlanetLayout layout() {
        return layout;
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return folded ? FOLDED_CODEC : CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        if (structures.isPresent()) {
            var allowed = structures.get().stream().map(Holder::value).collect(Collectors.toSet());
            sets = sets.filterElements(allowed::contains);
        }
        return super.createState(sets, random, seed);
    }

    private boolean intersectsWedge(ChunkAccess chunk) {
        var bounds = chunk.getPos();
        var face = layout.region(bounds.getMinBlockX(), bounds.getMinBlockZ());
        if (face == null || face == PlanetLayout.Face.SPACE) return false;
        // The lowest owned cell is nearest the face axis on both horizontal axes.
        int x = Mth.clamp(layout.offsetX(face), bounds.getMinBlockX(), bounds.getMaxBlockX());
        int z = Mth.clamp(0, bounds.getMinBlockZ(), bounds.getMaxBlockZ());
        return layout.firstOwnedY(x, z) < chunk.getMaxBuildHeight();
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
        if (!intersectsWedge(chunk)) {
            return CompletableFuture.completedFuture(chunk);
        }
        return super.fillFromNoise(executor, blender, random, structures, chunk).thenApply(this::clip);
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
        if (!intersectsWedge(chunk)) return;
        super.buildSurface(level, structures, random, chunk);
        clip(chunk);
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes,
                             StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {
        if (!intersectsWedge(chunk)) return;
        super.applyCarvers(level, seed, random, biomes, structures, chunk, step);
        clip(chunk);
    }

    private ChunkAccess clip(ChunkAccess chunk) {
        var pos = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < 16; dx++) {
            int x = chunk.getPos().getBlockX(dx);
            for (int dz = 0; dz < 16; dz++) {
                int z = chunk.getPos().getBlockZ(dz);
                int floor = layout.firstOwnedY(x, z);
                int shell = Math.max(chunk.getMinBuildHeight(), floor);
                int end = coreTop != Integer.MIN_VALUE ? Math.max(floor, coreTop - 1) : floor;
                end = Math.min(chunk.getMaxBuildHeight(), end);
                for (int y = chunk.getMinBuildHeight(); y < end; y++) {
                    if (chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()) {
                        y |= 15;
                        continue;
                    }
                    pos.set(x, y, z);
                    if (!chunk.getBlockState(pos).isAir()) chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
                }
                if (shell <= coreTop) {
                    for (int y = Math.max(shell, coreTop - 1); y <= Math.min(coreTop, chunk.getMaxBuildHeight() - 1); y++) {
                        pos.set(x, y, z);
                        chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), false);
                    }
                }
            }
        }
        return chunk;
    }

    public boolean canDecorate(BlockPos pos) {
        return pos.getY() > coreTop && pos.getY() >= layout.firstOwnedY(pos.getX(), pos.getZ());
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor heights, RandomState random) {
        int height = super.getBaseHeight(x, z, type, heights, random);
        int floor = layout.firstOwnedY(x, z);
        if (coreTop >= floor && coreTop >= heights.getMinBuildHeight() && coreTop < heights.getMaxBuildHeight()) {
            return Math.max(height, coreTop + 1);
        }
        return height > floor ? height : heights.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor heights, RandomState random) {
        var noise = generatorSettings().value().noiseSettings().clampToHeightAccessor(heights);
        int floor = layout.firstOwnedY(x, z);
        if (noise.height() < noise.getCellHeight() || floor >= noise.minY() + noise.height()) {
            return new NoiseColumn(noise.minY(), new BlockState[0]);
        }
        NoiseColumn column = super.getBaseColumn(x, z, heights, random);
        int end = Math.min(noise.minY() + noise.height(), Math.max(floor, coreTop + 1));
        for (int y = noise.minY(); y < end; y++) {
            boolean shell = y >= floor && y + 1 >= coreTop;
            column.setBlock(y, shell ? Blocks.BEDROCK.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        return column;
    }

    @Override
    public void createStructures(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager structures,
                                 ChunkAccess chunk, StructureTemplateManager templates) {
        if (!intersectsWedge(chunk)) return;
        super.createStructures(registries, state, structures, chunk, templates);
        chunk.getAllStarts().forEach((type, start) -> {
            if (start.isValid() && !contains(start.getBoundingBox())) chunk.setStartForStructure(type, StructureStart.INVALID_START);
        });
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        if (!intersectsWedge(chunk)) return;
        super.applyBiomeDecoration(level, chunk, structures);
        if (waterLanding.isPresent() && chunk.getPos().x == 0 && chunk.getPos().z == 0) {
            placeWaterLanding(level, waterLanding.get());
        }
    }

    private void placeWaterLanding(WorldGenLevel level, BlockState deck) {
        int y = getSeaLevel();
        if (y < level.getMinBuildHeight() || y + 2 >= level.getMaxBuildHeight()) return;
        // Leave shorelines, vegetation, structures and non-water fluids in place.
        for (BlockPos pos : BlockPos.betweenClosed(0, y, 0, 2, y, 2)) {
            var water = level.getFluidState(pos.below());
            if (!level.getBlockState(pos.below()).is(Blocks.WATER) || !water.is(FluidTags.WATER) || !water.isSource()
                || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above()) || !level.isEmptyBlock(pos.above(2))) return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(0, y, 0, 2, y, 2)) level.setBlock(pos, deck, 2);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
        if (intersectsWedge(level.getChunk(level.getCenter().x, level.getCenter().z, ChunkStatus.EMPTY))) super.spawnOriginalMobs(level);
    }

    private boolean contains(BoundingBox box) {
        var face = layout.region(box.minX(), box.minZ());
        if (face == null || face == PlanetLayout.Face.SPACE || layout.region(box.maxX(), box.maxZ()) != face) return false;
        return box.minY() >= layout.firstOwnedY(box.minX(), box.minZ())
            && box.minY() >= layout.firstOwnedY(box.minX(), box.maxZ())
            && box.minY() >= layout.firstOwnedY(box.maxX(), box.minZ())
            && box.minY() >= layout.firstOwnedY(box.maxX(), box.maxZ());
    }
}
