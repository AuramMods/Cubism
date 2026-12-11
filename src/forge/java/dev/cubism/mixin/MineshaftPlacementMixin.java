package dev.cubism.mixin;

import dev.cubism.worldgen.StructurePlacementClip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces$MineShaftPiece")
public abstract class MineshaftPlacementMixin implements StructurePlacementClip {
    @Unique private BoundingBox cubism$clip;

    @Override
    public BoundingBox cubism$clip() {
        return cubism$clip;
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/levelgen/structure/pieces/StructurePieceType;Lnet/minecraft/nbt/CompoundTag;)V", at = @At("RETURN"))
    private void cubism$loadClip(StructurePieceType type, CompoundTag tag, CallbackInfo callback) {
        if (tag.contains("CubismMineClip")) {
            cubism$clip = BoundingBox.CODEC.parse(NbtOps.INSTANCE, tag.get("CubismMineClip")).result()
                .orElseThrow(() -> new IllegalArgumentException("Invalid Cubism mineshaft clip"));
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void cubism$saveClip(StructurePieceSerializationContext context, CompoundTag tag, CallbackInfo callback) {
        if (cubism$clip != null) {
            BoundingBox.CODEC.encodeStart(NbtOps.INSTANCE, cubism$clip).result().ifPresent(value -> tag.put("CubismMineClip", value));
        }
    }
}
