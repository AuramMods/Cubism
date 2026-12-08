package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunk.class)
public abstract class ChunkPostProcessMixin {
    @Inject(method = "postProcessGeneration", at = @At("HEAD"))
    private void cubism$ownedPostProcessing(CallbackInfo ci) {
        var chunk = (LevelChunk)(Object)this;
        var layout = PlanetLayouts.of(chunk.getLevel());
        if (layout == null) return;
        var face = layout.region(chunk.getPos().getMinBlockX(), chunk.getPos().getMinBlockZ());
        if (face == null || face == PlanetLayout.Face.SPACE) return;
        // Vanilla reads the raw chunk but writes through the folded level. Clipped air must never update its owner.
        var sections = chunk.getPostProcessing();
        for (int i = 0; i < sections.length; i++) {
            if (sections[i] == null) continue;
            int sectionY = chunk.getSectionYFromSectionIndex(i);
            sections[i].removeIf((int packed) -> {
                var pos = ProtoChunk.unpackOffsetCoordinates((short)packed, sectionY, chunk.getPos());
                return pos.getY() < layout.firstOwnedY(pos.getX(), pos.getZ());
            });
        }
    }
}
