package dev.cubism.mixin;

import dev.cubism.tracking.FaceChunkTickets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.apache.commons.lang3.mutable.MutableObject;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
public abstract class FaceChunkMapMixin implements FaceChunkTickets.Tracking {
    @Shadow @Final private ServerLevel level;

    @Shadow
    protected abstract void updateChunkTracking(ServerPlayer player, ChunkPos pos,
        MutableObject<ClientboundLevelChunkWithLightPacket> packet, boolean before, boolean after);

    public void cubism$track(ServerPlayer player, ChunkPos pos, MutableObject<ClientboundLevelChunkWithLightPacket> packet,
            boolean before, boolean after) {
        updateChunkTracking(player, pos, packet, before, after);
    }

    @Inject(method = "getPlayers", at = @At("RETURN"), cancellable = true)
    private void cubism$includeNeighbors(ChunkPos pos, boolean border, CallbackInfoReturnable<List<ServerPlayer>> cir) {
        var windows = FaceChunkTickets.views(level);
        if (windows.isEmpty()) return;
        var current = cir.getReturnValue();
        List<ServerPlayer> extended = null;
        for (var player : level.players()) {
            var window = windows.get(player.getUUID());
            if (window == null || !window.contains(pos.toLong()) || current.contains(player)) continue;
            if (border && window.contains(ChunkPos.asLong(pos.x - 1, pos.z - 1))
                    && window.contains(ChunkPos.asLong(pos.x + 1, pos.z - 1))
                    && window.contains(ChunkPos.asLong(pos.x - 1, pos.z + 1))
                    && window.contains(ChunkPos.asLong(pos.x + 1, pos.z + 1))) continue;
            if (extended == null) extended = new ArrayList<>(current);
            extended.add(player);
        }
        if (extended != null) cir.setReturnValue(extended);
    }

    @Inject(method = "updateChunkTracking", at = @At("HEAD"), cancellable = true)
    private void cubism$retainNeighbor(ServerPlayer player, ChunkPos pos, MutableObject<ClientboundLevelChunkWithLightPacket> packet,
            boolean before, boolean after, CallbackInfo ci) {
        var window = FaceChunkTickets.views(level).get(player.getUUID());
        if (before != after && window != null && window.contains(pos.toLong())) ci.cancel();
    }
}
