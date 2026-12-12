package dev.cubism.worldgen;

import javax.annotation.Nullable;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public interface StructurePlacementClip {
    @Nullable BoundingBox cubism$clip();
}
