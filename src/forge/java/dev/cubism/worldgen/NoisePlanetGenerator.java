package dev.cubism.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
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
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class NoisePlanetGenerator extends NoiseBasedChunkGenerator implements PlanetGenerator {
    private static final MapCodec<Boolean> FOLD_MINESHAFTS = PlanetGenerator.setting("fold_mineshafts", Codec.BOOL, false);
    public static final Codec<NoisePlanetGenerator> CODEC = codec(Terrain.STORAGE);
    public static final Codec<NoisePlanetGenerator> FOLDED_CODEC = codec(Terrain.FOLDED);
    public static final Codec<NoisePlanetGenerator> ROUNDED_SEA_CODEC = codec(Terrain.ROUNDED_SEA);

    private enum Terrain { STORAGE, FOLDED, ROUNDED_SEA }

    private static Codec<NoisePlanetGenerator> codec(Terrain terrain) {
        return RecordCodecBuilder.create(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(NoisePlanetGenerator::getBiomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoisePlanetGenerator::generatorSettings),
            Codec.intRange(7, 62500).fieldOf("diameter_chunks").forGetter(g -> g.layout.diameterChunks()),
            RegistryCodecs.homogeneousList(Registries.STRUCTURE_SET).optionalFieldOf("structure_overrides").forGetter(g -> g.structures),
            BlockState.CODEC.optionalFieldOf("water_landing_block").forGetter(g -> g.waterLanding),
            Codec.intRange(2, 512).optionalFieldOf("core_depth").forGetter(g -> g.coreDepth),
            Codec.intRange(1, 511).optionalFieldOf("deepslate_depth").forGetter(g -> g.deepslateDepth),
            SPAWN_FACE.forGetter(NoisePlanetGenerator::spawnFace),
            PlanetClimate.CODEC.forGetter(g -> g.climate),
            PlanetGenerator.setting("face_biomes", PlanetFaceBiomes.SETS, Map.of()).forGetter(g -> g.faceBiomes),
            PlanetGenerator.setting("surface_strongholds", Codec.BOOL, false).forGetter(g -> g.surfaceStrongholds),
            FOLD_JIGSAWS.forGetter(NoisePlanetGenerator::foldJigsaws),
            FOLD_MINESHAFTS.forGetter(g -> g.foldMineshafts)
        ).apply(instance, (biomes, settings, size, structures, landing, core, deepslate, spawnFace, climate, sets, strongholds, jigsaws, mines) ->
            new NoisePlanetGenerator(biomes, settings, new PlanetLayout(size), terrain, structures, landing, core, deepslate,
                spawnFace, climate, sets, strongholds, jigsaws, mines)));
    }

    private final PlanetLayout layout;
    private final Face spawnFace;
    private final Terrain terrain;
    private final PlanetSea sea;
    private final PlanetClimate climate;
    private final Map<Direction, List<ResourceKey<Biome>>> faceBiomes;
    private final Optional<HolderSet<StructureSet>> structures;
    private final Optional<BlockState> waterLanding;
    private final Optional<Integer> coreDepth;
    private final Optional<Integer> deepslateDepth;
    private final boolean surfaceStrongholds;
    private final boolean foldJigsaws;
    private final boolean foldMineshafts;
    private final PlanetLayers layers;
    private final int coreTop;

    private NoisePlanetGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings, PlanetLayout layout, Terrain terrain,
                                 Optional<HolderSet<StructureSet>> structures, Optional<BlockState> waterLanding, Optional<Integer> coreDepth,
                                 Optional<Integer> deepslateDepth, Face spawnFace, PlanetClimate climate,
                                 Map<Direction, List<ResourceKey<Biome>>> sets, boolean surfaceStrongholds, boolean foldJigsaws,
                                 boolean foldMineshafts) {
        super(PlanetFaceBiomes.apply(biomes, layout, sets), settings);
        faceBiomes = Map.copyOf(sets);
        this.layout = layout;
        this.spawnFace = spawnFace;
        this.terrain = terrain;
        sea = terrain == Terrain.ROUNDED_SEA ? new PlanetSea(layout, settings.value()) : null;
        this.climate = climate;
        this.structures = structures;
        this.waterLanding = waterLanding;
        this.coreDepth = coreDepth;
        this.deepslateDepth = deepslateDepth;
        this.surfaceStrongholds = surfaceStrongholds;
        this.foldJigsaws = foldJigsaws;
        this.foldMineshafts = foldMineshafts;
        int effectiveCore = Math.min(layout.radius() - 1, coreDepth.orElse(128));
        layers = deepslateDepth.map(depth -> new PlanetLayers(Math.min(depth, effectiveCore - 1), effectiveCore)).orElse(null);
        coreTop = coreDepth.isPresent() || layers != null ? PlanetLayout.SURFACE_Y - effectiveCore : Integer.MIN_VALUE;
    }

    public PlanetLayers layers() {
        return layers;
    }

    public PlanetSea sea() {
        return sea;
    }

    public PlanetLayout surfaceLayout() {
        return terrain == Terrain.ROUNDED_SEA ? layout : null;
    }

    @Override
    public int terrainRounding() {
        return terrain == Terrain.STORAGE ? 0 : PlanetLayout.TERRAIN_ROUNDING;
    }

    @Override
    public boolean foldJigsaws() {
        return foldJigsaws;
    }

    boolean foldMineshafts() {
        return foldMineshafts;
    }

    int decorationFloor(LevelHeightAccessor heights) {
        return Math.max(heights.getMinBuildHeight(), coreTop + 1);
    }

    public Holder<NoiseGeneratorSettings> randomSettings() {
        var settings = generatorSettings();
        boolean folded = terrain != Terrain.STORAGE;
        if (!folded && climate.equals(PlanetClimate.DEFAULT)) return settings;
        var original = settings.value();
        var router = folded ? PlanetDensity.fold(original.noiseRouter(), layout, layers) : original.noiseRouter();
        return Holder.direct(new NoiseGeneratorSettings(original.noiseSettings(), original.defaultBlock(), original.defaultFluid(),
            climate.apply(router, layout), original.surfaceRule(), original.spawnTarget(), original.seaLevel(),
            original.disableMobGeneration(), original.isAquifersEnabled(), original.oreVeinsEnabled(), original.useLegacyRandomSource()));
    }

    @Override
    public Face spawnFace() {
        return spawnFace;
    }

    public PlanetLayout layout() {
        return layout;
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return switch (terrain) {
            case STORAGE -> CODEC;
            case FOLDED -> FOLDED_CODEC;
            case ROUNDED_SEA -> ROUNDED_SEA_CODEC;
        };
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        if (structures.isPresent()) {
            var allowed = structures.get().stream().map(Holder::value).collect(Collectors.toSet());
            sets = sets.filterElements(allowed::contains);
        }
        var state = super.createState(sets, random, seed);
        if (surfaceStrongholds) ((PlanetStrongholds.Rings)state).cubism$useStrongholdLayout(layout);
        return state;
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

    @Override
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
        PlanetJigsawFolds.createStarts(this, registries, state, structures, chunk, templates, super::createStructures);
    }

    @Override
    public StructureStart fitStart(StructureStart start, ChunkAccess chunk, RandomState random) {
        if (foldMineshafts && PlanetMineshafts.hasSavedPlacement(start)) return start;
        if (surfaceStrongholds && start.getStructure().type() == StructureType.STRONGHOLD) {
            return PlanetStrongholds.fit(this, start, Math.max(chunk.getMinBuildHeight(), coreTop + 1),
                Math.min(chunk.getMaxBuildHeight() - 1, getSeaLevel() - 10));
        }
        return PlanetGenerator.super.fitStart(start, chunk, random);
    }

    public Structure.GenerationStub planAncientCity(Structure.GenerationStub start, LevelHeightAccessor heights) {
        if (coreTop == Integer.MIN_VALUE) return start;
        int floor = Math.max(heights.getMinBuildHeight(), coreTop + 5);
        int ceiling = Math.min(heights.getMaxBuildHeight() - 1, PlanetLayout.SURFACE_Y - 16);
        // The stub position belongs to the biome check. Lift the connected pieces before Forge saves their bounds.
        return new Structure.GenerationStub(start.position(), builder -> {
            var generated = start.getPiecesBuilder();
            if (generated.isEmpty()) return;
            var bounds = generated.getBoundingBox();
            int lift = Math.max(0, floor - bounds.minY());
            if (lift > 0 && bounds.maxY() + lift > ceiling) return;
            for (var piece : generated.build().pieces()) {
                if (lift > 0) {
                    piece.move(0, lift, 0);
                    if (piece instanceof PoolElementStructurePiece pool) {
                        pool.getJunctions().replaceAll(junction -> new JigsawJunction(junction.getSourceX(),
                            junction.getSourceGroundY() + lift, junction.getSourceZ(), junction.getDeltaY(), junction.getDestProjection()));
                    }
                }
                builder.addPiece(piece);
            }
        });
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        if (!intersectsWedge(chunk)) return;
        super.applyBiomeDecoration(level, chunk, structures);
        if (waterLanding.isPresent() && chunk.getPos().equals(arrivalChunk())) {
            placeWaterLanding(level, waterLanding.get());
        }
    }

    private void placeWaterLanding(WorldGenLevel level, BlockState deck) {
        int x = layout.offsetX(spawnFace);
        int y = getSeaLevel();
        if (y < level.getMinBuildHeight() || y + 2 >= level.getMaxBuildHeight()) return;
        // Leave shorelines, vegetation, structures and non-water fluids in place.
        for (BlockPos pos : BlockPos.betweenClosed(x, y, 0, x + 2, y, 2)) {
            var water = level.getFluidState(pos.below());
            if (!level.getBlockState(pos.below()).is(Blocks.WATER) || !water.is(FluidTags.WATER) || !water.isSource()
                || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above()) || !level.isEmptyBlock(pos.above(2))) return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(x, y, 0, x + 2, y, 2)) level.setBlock(pos, deck, 2);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
        if (intersectsWedge(level.getChunk(level.getCenter().x, level.getCenter().z, ChunkStatus.EMPTY))) super.spawnOriginalMobs(level);
    }
}
