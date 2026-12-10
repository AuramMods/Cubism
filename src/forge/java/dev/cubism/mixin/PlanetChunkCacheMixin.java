package dev.cubism.mixin;

import dev.cubism.client.PlanetChunkRefresh;
import dev.cubism.network.PlanetLayouts;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkEvent;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientChunkCache.class)
public abstract class PlanetChunkCacheMixin {
    @Shadow @Final ClientLevel level;
    // Packets own the lifetime. A change of camera strip can retain chunks on both faces.
    @Unique private volatile Map<Long, LevelChunk> cubism$chunks;

    @Inject(method = "replaceWithPacketData", at = @At("HEAD"), cancellable = true)
    private void cubism$receive(int x, int z, FriendlyByteBuf data, CompoundTag heights,
            Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> entities, CallbackInfoReturnable<LevelChunk> cir) {
        if (cubism$chunks == null) {
            if (PlanetLayouts.of(level) == null) return;
            cubism$chunks = new ConcurrentHashMap<>();
        }
        var pos = new ChunkPos(x, z);
        long key = HashCommon.mix(pos.toLong());
        var previous = cubism$chunks.get(key);
        LevelChunk chunk;
        if (previous == null) {
            chunk = new LevelChunk(level, pos);
            chunk.replaceWithPacketData(data, heights, entities);
        } else {
            chunk = previous;
            PlanetChunkRefresh.read(() -> chunk.replaceWithPacketData(data, heights, entities));
        }
        cubism$chunks.put(key, chunk);
        level.onChunkLoaded(pos);
        MinecraftForge.EVENT_BUS.post(new ChunkEvent.Load(chunk, false));
        cir.setReturnValue(chunk);
    }

    @Unique
    private LevelChunk cubism$lookup(int x, int z) {
        var chunks = cubism$chunks;
        return chunks == null ? null : chunks.get(HashCommon.mix(ChunkPos.asLong(x, z)));
    }

    @Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/LevelChunk;",
            at = @At("HEAD"), cancellable = true)
    private void cubism$get(int x, int z, ChunkStatus status, boolean required, CallbackInfoReturnable<LevelChunk> cir) {
        var chunk = cubism$lookup(x, z);
        if (chunk != null) cir.setReturnValue(chunk);
    }

    @Dynamic("Added to ClientChunkCache by Neo-Voxy on Auram")
    @Inject(method = "voxy$cheekyGetChunk", remap = false, require = 0, at = @At("HEAD"), cancellable = true)
    private void cubism$voxyChunk(int x, int z, CallbackInfoReturnable<LevelChunk> cir) {
        var chunk = cubism$lookup(x, z);
        if (chunk != null) cir.setReturnValue(chunk);
    }

    @Inject(method = "replaceBiomes", at = @At("HEAD"), cancellable = true)
    private void cubism$biomes(int x, int z, FriendlyByteBuf data, CallbackInfo ci) {
        var chunk = cubism$lookup(x, z);
        if (chunk != null) {
            chunk.replaceBiomes(data);
            ci.cancel();
        }
    }

    @Inject(method = "drop", at = @At("HEAD"))
    private void cubism$forget(int x, int z, CallbackInfo ci) {
        if (cubism$chunks == null) return;
        var chunk = cubism$chunks.remove(HashCommon.mix(ChunkPos.asLong(x, z)));
        if (chunk != null) {
            MinecraftForge.EVENT_BUS.post(new ChunkEvent.Unload(chunk));
            level.unload(chunk);
        }
    }

    @Inject(method = "getLoadedChunksCount", at = @At("RETURN"), cancellable = true)
    private void cubism$count(CallbackInfoReturnable<Integer> cir) {
        if (cubism$chunks != null) cir.setReturnValue(cir.getReturnValueI() + cubism$chunks.size());
    }
}
