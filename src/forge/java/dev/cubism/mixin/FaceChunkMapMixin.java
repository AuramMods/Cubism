package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.tracking.FaceChunkTickets;
import dev.cubism.worldgen.NoisePlanetGenerator;
import dev.cubism.worldgen.PlanetGenerator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.apache.commons.lang3.mutable.MutableObject;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
public abstract class FaceChunkMapMixin implements FaceChunkTickets.Tracking {
    @Shadow @Final private ServerLevel level;

    // RandomState binds the runtime nodes to the seed. Other callers still see the registered settings holder.
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/NoiseBasedChunkGenerator;generatorSettings()Lnet/minecraft/core/Holder;"))
    private Holder<NoiseGeneratorSettings> cubism$seedPlanetNoise(NoiseBasedChunkGenerator generator) {
        return generator instanceof NoisePlanetGenerator planet ? planet.randomSettings() : generator.generatorSettings();
    }

    @Shadow
    protected abstract void updateChunkTracking(ServerPlayer player, ChunkPos pos,
        MutableObject<ClientboundLevelChunkWithLightPacket> packet, boolean before, boolean after);

    public void cubism$track(ServerPlayer player, ChunkPos pos, MutableObject<ClientboundLevelChunkWithLightPacket> packet,
            boolean before, boolean after) {
        updateChunkTracking(player, pos, packet, before, after);
    }

    @Unique private final Map<ServerPlayer, LongSet> cubism$leaving = new WeakHashMap<>();

    public LongSet cubism$takeDepartures(ServerPlayer player) {
        var chunks = cubism$leaving.remove(player);
        return chunks == null ? LongSet.of() : chunks;
    }

    @Redirect(method = "move", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/server/level/ChunkMap;updateChunkTracking(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/ChunkPos;Lorg/apache/commons/lang3/mutable/MutableObject;ZZ)V"))
    private void cubism$moveWatch(ChunkMap map, ServerPlayer player, ChunkPos pos,
            MutableObject<ClientboundLevelChunkWithLightPacket> packet, boolean before, boolean after) {
        if (before != after && level.getChunkSource().getGenerator() instanceof PlanetGenerator) {
            if (before) {
                // The previous local column can become a folded neighbor on this very tick.
                cubism$leaving.computeIfAbsent(player, unused -> new LongOpenHashSet()).add(pos.toLong());
                return;
            }
            var leaving = cubism$leaving.get(player);
            if (leaving != null && leaving.remove(pos.toLong())) return;
        }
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

    @Inject(method = "anyPlayerCloseEnoughForSpawning", at = @At("RETURN"), cancellable = true)
    private void cubism$spawnAcrossFolds(ChunkPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        for (var player : level.players()) {
            if (cubism$foldedSpawnRange(layout, pos, player)) {
                cir.setReturnValue(true);
                return;
            }
        }
    }

    @Inject(method = "getPlayersCloseForSpawning", at = @At("RETURN"), cancellable = true)
    private void cubism$countMobsAcrossFolds(ChunkPos pos, CallbackInfoReturnable<List<ServerPlayer>> cir) {
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;
        var current = cir.getReturnValue();
        List<ServerPlayer> extended = null;
        for (var player : level.players()) {
            if (!cubism$foldedSpawnRange(layout, pos, player) || current.contains(player)) continue;
            if (extended == null) extended = new ArrayList<>(current);
            extended.add(player);
        }
        if (extended != null) cir.setReturnValue(extended);
    }

    @Unique
    private boolean cubism$foldedSpawnRange(PlanetLayout layout, ChunkPos pos, ServerPlayer player) {
        if (player.isSpectator() || !FaceChunkTickets.simulatesNeighbor(level, player, pos.toLong())) return false;
        int x = pos.getMiddleBlockX(), z = pos.getMiddleBlockZ();
        var projected = layout.inFrame(layout.region(x, z), player.position());
        double dx = projected.x - x, dz = projected.z - z;
        // Keep vanilla's spawn radius in the receiving face, inside the already-ticketed simulation window.
        return dx * dx + dz * dz < 128.0 * 128.0;
    }
}
