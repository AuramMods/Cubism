package dev.cubism.worldgen;

import javax.annotation.Nullable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public interface JigsawPlacementClip extends StructurePlacementClip {
    @Nullable ChunkPos cubism$foldSource();
    void cubism$setClip(BoundingBox clip, @Nullable ChunkPos foldSource, @Nullable JigsawRoadGrade road);
}
