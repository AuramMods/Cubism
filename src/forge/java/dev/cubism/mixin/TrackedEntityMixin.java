package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.tracking.FaceChunkTickets;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class TrackedEntityMixin {
    @Shadow @Final private Entity entity;

    @Redirect(method = "updatePlayer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;position()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 cubism$trackingPosition(ServerPlayer player) {
        var position = player.position();
        var level = player.serverLevel();
        var visible = FaceChunkTickets.views(level).get(player.getUUID());
        if (visible == null || !visible.contains(entity.chunkPosition().toLong())) return position;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return position;
        var from = layout.region(player.getBlockX(), player.getBlockZ());
        var to = layout.region(entity.getBlockX(), entity.getBlockZ());
        return from == null || to == null || from == to ? position : layout.toStorage(to, layout.toCube(from, position));
    }
}
