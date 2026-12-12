package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import me.jellysquid.mods.sodium.client.render.chunk.map.ChunkStatus;
import me.jellysquid.mods.sodium.client.render.chunk.map.ChunkTrackerHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.map.ChunkTracker", remap = false)
public abstract class PlanetChunkTrackerMixin {
    @Redirect(method = "updateMerged(II)V", at = @At(value = "INVOKE",
        target = "Lit/unimi/dsi/fastutil/longs/Long2IntOpenHashMap;get(J)I", ordinal = 1))
    private int cubism$requireNeighborsInStorage(Long2IntOpenHashMap statuses, long neighbor) {
        int status = statuses.get(neighbor);
        if (status != 0) return status;

        var level = Minecraft.getInstance().level;
        if (level == null || ChunkTrackerHolder.get(level) != (Object)this) return status;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return status;

        // Off-face subscriptions end at the strip boundary. The mesh uses empty padding there.
        int x = (ChunkPos.getX(neighbor) << 4) + 8;
        int z = (ChunkPos.getZ(neighbor) << 4) + 8;
        return layout.region(x, z) == null ? ChunkStatus.FLAG_ALL : status;
    }
}
