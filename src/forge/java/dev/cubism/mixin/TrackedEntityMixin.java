package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.tracking.FaceChunkTickets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class TrackedEntityMixin {
    @Shadow @Final private Entity entity;

    // Witchery may supply a scrying position before vanilla calculates this separation.
    @ModifyVariable(method = "updatePlayer", at = @At("STORE"), ordinal = 0)
    private Vec3 cubism$trackingDelta(Vec3 delta, ServerPlayer player) {
        var level = player.serverLevel();
        var visible = FaceChunkTickets.views(level).get(player.getUUID());
        if (visible == null || !visible.contains(entity.chunkPosition().toLong())) return delta;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return delta;
        Vec3 observer = entity.position().add(delta);
        var from = layout.region(Mth.floor(observer.x), Mth.floor(observer.z));
        var to = layout.region(entity.getBlockX(), entity.getBlockZ());
        return from == null || to == null || from == to ? delta
            : layout.toStorage(to, layout.toCube(from, observer)).subtract(entity.position());
    }
}
