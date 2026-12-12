package dev.cubism.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraftforge.common.Tags;

public record JigsawRoadGrade(Direction outward, int seam, int height) {
    public static final Codec<JigsawRoadGrade> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Direction.CODEC.fieldOf("outward").forGetter(JigsawRoadGrade::outward),
        Codec.INT.fieldOf("seam").forGetter(JigsawRoadGrade::seam),
        Codec.INT.fieldOf("height").forGetter(JigsawRoadGrade::height)
    ).apply(instance, JigsawRoadGrade::new));

    private static final int APPROACH = 4;
    private static final ThreadLocal<Placement> ACTIVE = new ThreadLocal<>();

    private record Placement(JigsawRoadGrade grade, List<BlockPos> clearances) {}

    public static List<StructureBlockInfo> gradeBlocks(ServerLevelAccessor level, BlockPos origin, StructurePlaceSettings settings,
                                                      List<StructureBlockInfo> template, List<StructureBlockInfo> processed) {
        Placement placement = ACTIVE.get();
        if (placement == null || !(level instanceof WorldGenRegion region)
            || !(region.getLevel().getChunkSource().getGenerator() instanceof PlanetGenerator planet)) return processed;
        return placement.grade().grade(region, planet, origin, settings, template, processed, placement.clearances());
    }

    public void place(WorldGenLevel level, PlanetGenerator planet, Runnable placement) {
        Placement previous = ACTIVE.get();
        var clearances = new ArrayList<BlockPos>();
        ACTIVE.set(new Placement(this, clearances));
        try {
            placement.run();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
        for (BlockPos road : clearances) {
            if (isRoadSurface(level.getBlockState(road))) clearLip(level, planet, road);
        }
    }

    private List<StructureBlockInfo> grade(WorldGenRegion level, PlanetGenerator planet, BlockPos origin, StructurePlaceSettings settings,
                                           List<StructureBlockInfo> template, List<StructureBlockInfo> processed,
                                           List<BlockPos> clearances) {
        BoundingBox writable = settings.getBoundingBox();
        if (writable == null) return processed;

        // The template identifies the road even when its biome processor replaces a path block with grass.
        var road = new HashSet<Long>();
        for (StructureBlockInfo block : template) {
            if (block.pos().getY() != 0 || !isRoad(block.state())) continue;
            BlockPos pos = StructureTemplate.calculateRelativePosition(settings, block.pos()).offset(origin);
            if (writable.intersects(pos.getX(), pos.getZ(), pos.getX(), pos.getZ()) && distance(pos) < APPROACH) {
                road.add(column(pos));
            }
        }
        if (road.isEmpty()) return processed;

        var surfaces = new HashMap<Long, StructureBlockInfo>();
        for (StructureBlockInfo block : processed) {
            long key = column(block.pos());
            if (road.contains(key) && writable.isInside(block.pos()) && isRoadSurface(block.state())) {
                surfaces.merge(key, block, (bottom, next) -> next.pos().getY() < bottom.pos().getY() ? next : bottom);
            }
        }

        var terrain = new ArrayList<StructureBlockInfo>();
        var shifts = new HashMap<Long, Integer>();
        surfaces.forEach((key, block) -> {
            BlockPos old = block.pos();
            int distance = distance(old);
            int target = Mth.clamp(old.getY(), height - distance, height + distance);
            int shift = target - old.getY();
            if (shift != 0) {
                if (Math.abs(shift) > APPROACH || !reshape(level, planet, writable, old, target, block.state(), terrain)) return;
                shifts.put(key, shift);
            }
            if (distance == 0) clearances.add(old.above(shift));
        });
        if (shifts.isEmpty()) return processed;
        for (StructureBlockInfo block : processed) {
            Integer shift = shifts.get(column(block.pos()));
            terrain.add(shift == null ? block : new StructureBlockInfo(block.pos().above(shift), block.state(), block.nbt()));
        }
        return terrain;
    }

    private int distance(BlockPos pos) {
        return Math.abs(outward.getAxis().choose(pos.getX(), 0, pos.getZ()) - seam);
    }

    private static long column(BlockPos pos) {
        return ChunkPos.asLong(pos.getX(), pos.getZ());
    }

    private static boolean isRoad(BlockState state) {
        return state.is(Blocks.DIRT_PATH) || state.is(Blocks.SMOOTH_SANDSTONE) || state.is(Blocks.TERRACOTTA);
    }

    private static boolean isRoadSurface(BlockState state) {
        return isRoad(state) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT)
            || state.is(Blocks.GRAVEL) || state.is(Blocks.SNOW_BLOCK);
    }

    private static boolean reshape(ServerLevelAccessor level, PlanetGenerator planet, BoundingBox writable, BlockPos old,
                                   int target, BlockState surface, List<StructureBlockInfo> terrain) {
        int y0 = Math.min(old.getY(), target);
        int y1 = Math.max(old.getY(), target + 2);
        var pos = new BlockPos.MutableBlockPos();
        for (int y = y0; y <= y1; y++) {
            pos.set(old.getX(), y, old.getZ());
            if (!writable.isInside(pos) || !planet.canDecorate(pos)) return false;
            BlockState state = level.getBlockState(pos);
            // Preserve waterways and any structure block already occupying the ramp column.
            if (!dryGround(state)) return false;
        }
        BlockState fill = surface.is(Blocks.SMOOTH_SANDSTONE) || surface.is(Blocks.TERRACOTTA)
            ? Blocks.SANDSTONE.defaultBlockState() : Blocks.DIRT.defaultBlockState();
        for (int y = y0; y < target; y++) {
            terrain.add(new StructureBlockInfo(new BlockPos(old.getX(), y, old.getZ()), fill, null));
        }
        for (int y = target + 1; y <= y1; y++) {
            pos.set(old.getX(), y, old.getZ());
            if (!level.getBlockState(pos).isAir()) terrain.add(new StructureBlockInfo(pos.immutable(), Blocks.AIR.defaultBlockState(), null));
        }
        return true;
    }

    private static boolean dryGround(BlockState state) {
        return !state.hasBlockEntity() && state.getFluidState().isEmpty() && (state.isAir() || state.canBeReplaced()
            || state.is(Blocks.DIRT_PATH) || state.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || state.is(Tags.Blocks.ORES));
    }

    private void clearLip(WorldGenLevel level, PlanetGenerator planet, BlockPos road) {
        // The first row outside the hinge can still own blocks above the road, in the player's way during the turn.
        var lip = road.relative(outward);
        var cut = new ArrayList<BlockPos>(2);
        for (int dy = 1; dy <= 2; dy++) {
            BlockPos pos = lip.above(dy);
            if (level.isOutsideBuildHeight(pos) || !planet.canDecorate(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.DIRT_PATH) || !dryGround(state)) return;
            if (!state.isAir()) cut.add(pos);
        }
        for (BlockPos pos : cut) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
