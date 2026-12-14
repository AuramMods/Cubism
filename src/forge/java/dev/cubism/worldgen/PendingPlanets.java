package dev.cubism.worldgen;

import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import dev.cubism.mixin.PlanetServerAccess;
import dev.cubism.network.PlanetLayouts;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;

/** Keep unvisited mirrors out of the startup dimension registry, including across restarts. */
public final class PendingPlanets extends SavedData {
    private final Map<ResourceLocation, String> definitions = new HashMap<>();

    static PendingPlanets of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(tag -> load(server, tag), PendingPlanets::new, "cubism_pending_planets");
    }

    private static PendingPlanets load(MinecraftServer server, CompoundTag tag) {
        var pending = new PendingPlanets();
        for (String key : tag.getAllKeys()) {
            var id = ResourceLocation.parse(key);
            // On a crash the published ZIP can reach disk before this SavedData does.
            if (server.getLevel(ResourceKey.create(Registries.DIMENSION, id)) != null) pending.setDirty();
            else pending.definitions.put(id, new String(tag.getByteArray(key), StandardCharsets.UTF_8));
        }
        return pending;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        definitions.forEach((id, json) -> tag.putByteArray(id.toString(), json.getBytes(StandardCharsets.UTF_8)));
        return tag;
    }

    boolean add(ResourceLocation id, String json) {
        if (definitions.putIfAbsent(id, json) != null) return false;
        setDirty();
        return true;
    }

    public static Set<ResourceLocation> ids(MinecraftServer server) {
        return Set.copyOf(of(server).definitions.keySet());
    }

    static boolean waiting(MinecraftServer server, ResourceLocation id) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, id)) == null && of(server).definitions.containsKey(id);
    }

    public static ServerLevel open(MinecraftServer server, ResourceLocation id) throws CommandSyntaxException {
        var pending = of(server);
        String json = pending.definitions.get(id);
        if (json == null) return null;
        ServerLevel level;
        try {
            var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
            var stem = LevelStem.CODEC.parse(ops, JsonParser.parseString(json)).getOrThrow(false, LogUtils.getLogger()::error);
            if (!(stem.generator() instanceof PlanetGenerator)) throw new IllegalArgumentException("Invalid planet generator");
            level = activate(server, ResourceKey.create(Registries.DIMENSION, id), stem, json);
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("Opening planet {}", id, e);
            throw new SimpleCommandExceptionType(Component.literal("Could not open " + id + ". " + e.getMessage())).create();
        }
        pending.definitions.remove(id);
        pending.setDirty();
        server.getPlayerList().getPlayers().forEach(PlanetLayouts::syncLayouts);
        return level;
    }

    // Match MinecraftServer.createLevels for a secondary level. Forge snapshots the world map for ticking.
    @SuppressWarnings("deprecation")
    private static ServerLevel activate(MinecraftServer server, ResourceKey<Level> key, LevelStem stem, String json) throws IOException {
        var data = server.getWorldData();
        var overworld = server.overworld();
        var border = overworld.getWorldBorder();
        var level = new ServerLevel(server, Util.backgroundExecutor(), ((PlanetServerAccess)server).cubism$storage(),
            new DerivedLevelData(data, data.overworldData()), key, stem, new LoggerChunkProgressListener(0),
            data.isDebugWorld(), BiomeManager.obfuscateSeed(overworld.getSeed()), List.of(), false, overworld.getRandomSequences());
        var listener = new BorderChangeListener.DelegateBorderChangeListener(level.getWorldBorder());
        var worlds = server.forgeGetWorldMap();
        var packs = server.getWorldPath(LevelResource.DATAPACK_DIR);
        try {
            level.getWorldBorder().applySettings(border.createSettings());
            PlanetPack.create(packs, key.location(), json);
            border.addListener(listener);
            worlds.put(key, level);
            server.markWorldsDirty();
            MinecraftForge.EVENT_BUS.post(new LevelEvent.Load(level));
            return level;
        } catch (IOException | RuntimeException failure) {
            if (worlds.remove(key, level)) {
                server.markWorldsDirty();
                border.removeListener(listener);
                try {
                    Files.deleteIfExists(PlanetPack.path(packs, key.location()));
                    MinecraftForge.EVENT_BUS.post(new LevelEvent.Unload(level));
                } catch (IOException | RuntimeException cleanup) {
                    failure.addSuppressed(cleanup);
                }
            }
            try {
                level.close();
            } catch (IOException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }
}
