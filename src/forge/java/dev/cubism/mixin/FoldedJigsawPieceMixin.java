package dev.cubism.mixin;

import dev.cubism.worldgen.JigsawPlacementClip;
import dev.cubism.worldgen.JigsawRoadGrade;
import dev.cubism.worldgen.JigsawTerrain;
import dev.cubism.worldgen.PlanetGenerator;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PoolElementStructurePiece.class)
public abstract class FoldedJigsawPieceMixin implements JigsawPlacementClip {
    @Unique private static final String CUBISM_CLIP = "CubismClip";
    @Unique private static final String CUBISM_SOURCE = "CubismFoldSource";
    @Unique private static final String CUBISM_ROAD = "CubismRoadGrade";
    @Unique private BoundingBox cubism$clip;
    @Unique private ChunkPos cubism$foldSource;
    @Unique private JigsawRoadGrade cubism$road;

    @Shadow public abstract void place(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                       RandomSource random, BoundingBox writable, BlockPos reference, boolean keepJigsaws);
    @Shadow public abstract void move(int x, int y, int z);

    @Override
    public BoundingBox cubism$clip() {
        return cubism$clip;
    }

    @Override
    public ChunkPos cubism$foldSource() {
        return cubism$foldSource;
    }

    @Override
    public void cubism$setClip(BoundingBox clip, @Nullable ChunkPos foldSource, @Nullable JigsawRoadGrade road) {
        cubism$clip = clip;
        cubism$foldSource = foldSource;
        cubism$road = road;
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Lnet/minecraft/world/level/levelgen/structure/pools/StructurePoolElement;Lnet/minecraft/core/BlockPos;ILnet/minecraft/world/level/block/Rotation;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;)V", at = @At("RETURN"))
    private void cubism$seatRoot(StructureTemplateManager templates, StructurePoolElement element, BlockPos pos, int delta,
                                 Rotation rotation, BoundingBox box, CallbackInfo callback) {
        JigsawTerrain plan = JigsawTerrain.active();
        if (plan == null) return;
        var shift = plan.seatRoot(box);
        if (!shift.equals(BlockPos.ZERO)) move(shift.getX(), 0, shift.getZ());
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/levelgen/structure/pieces/StructurePieceSerializationContext;Lnet/minecraft/nbt/CompoundTag;)V",
        at = @At("RETURN"))
    private void cubism$loadClip(StructurePieceSerializationContext context, CompoundTag tag, CallbackInfo callback) {
        if (tag.contains(CUBISM_CLIP)) {
            cubism$clip = BoundingBox.CODEC.parse(NbtOps.INSTANCE, tag.get(CUBISM_CLIP)).result()
                .orElseThrow(() -> new IllegalArgumentException("Invalid Cubism jigsaw clip"));
            if (tag.contains(CUBISM_SOURCE, Tag.TAG_LONG)) cubism$foldSource = new ChunkPos(tag.getLong(CUBISM_SOURCE));
            if (tag.contains(CUBISM_ROAD)) cubism$road = JigsawRoadGrade.CODEC.parse(NbtOps.INSTANCE, tag.get(CUBISM_ROAD)).result().orElse(null);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void cubism$saveClip(StructurePieceSerializationContext context, CompoundTag tag, CallbackInfo callback) {
        if (cubism$clip != null) {
            BoundingBox.CODEC.encodeStart(NbtOps.INSTANCE, cubism$clip).result().ifPresent(encoded -> tag.put(CUBISM_CLIP, encoded));
            if (cubism$foldSource != null) tag.putLong(CUBISM_SOURCE, cubism$foldSource.toLong());
            if (cubism$road != null) JigsawRoadGrade.CODEC.encodeStart(NbtOps.INSTANCE, cubism$road).result()
                .ifPresent(encoded -> tag.put(CUBISM_ROAD, encoded));
        }
    }

    @Inject(method = "postProcess", at = @At("HEAD"), cancellable = true)
    private void cubism$placeOnlySlice(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                       RandomSource random, BoundingBox writable, ChunkPos chunk, BlockPos reference,
                                       CallbackInfo callback) {
        if (cubism$clip == null) return;
        callback.cancel();
        if (!cubism$clip.intersects(writable)) return;
        // Gravity processors can move template blocks vertically. The fold limits the horizontal footprint.
        var box = new BoundingBox(Math.max(writable.minX(), cubism$clip.minX()), writable.minY(),
            Math.max(writable.minZ(), cubism$clip.minZ()), Math.min(writable.maxX(), cubism$clip.maxX()),
            writable.maxY(), Math.min(writable.maxZ(), cubism$clip.maxZ()));
        if (cubism$road != null && generator instanceof PlanetGenerator planet) {
            cubism$road.place(level, planet, () -> place(level, structures, generator, random, box, reference, false));
        } else {
            place(level, structures, generator, random, box, reference, false);
        }
    }
}
