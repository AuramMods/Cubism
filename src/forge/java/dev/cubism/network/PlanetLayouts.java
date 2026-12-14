package dev.cubism.network;

import com.mojang.logging.LogUtils;
import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.mixin.PlanetMovementAccess;
import dev.cubism.seam.PlanetCrossing;
import dev.cubism.worldgen.OrbitalSurface;
import dev.cubism.worldgen.PlanetGenerator;
import dev.cubism.worldgen.PendingPlanets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetLayouts {
    private static final String VERSION = "7";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(Cubism.ID, "planet_layouts"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static volatile Set<ResourceLocation> destinations = Set.of();
    private static volatile Map<ResourceLocation, PlanetLayout> client = Map.of();

    private static final Map<ServerLevel, OrbitalMaps> surfaces = new IdentityHashMap<>();
    private static final Map<ResourceLocation, OrbitalSurface> clientSurfaces = new HashMap<>();

    private PlanetLayouts() {}

    public static void register() {
        CHANNEL.messageBuilder(Snapshot.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(Snapshot::write).decoder(Snapshot::read).consumerMainThread(Snapshot::install).add();
        CHANNEL.messageBuilder(SurfacePacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SurfacePacket::write).decoder(SurfacePacket::read).consumerMainThread(SurfacePacket::install).add();
        CHANNEL.messageBuilder(PlayerCrossing.class, 2, NetworkDirection.PLAY_TO_SERVER)
            .encoder(PlayerCrossing::write).decoder(PlayerCrossing::read).consumerMainThread(PlayerCrossing::move).add();
    }

    public static void sendPlayerCrossing(Player player) {
        var anchor = new ServerboundMovePlayerPacket.PosRot(player.getX(), player.getY(), player.getZ(),
            player.getYRot(), player.getXRot(), player.onGround());
        CHANNEL.sendToServer(new PlayerCrossing(player.level().dimension().location(), anchor));
    }

    private record PlayerCrossing(ResourceLocation dimension, ServerboundMovePlayerPacket.PosRot anchor) {
        private static PlayerCrossing read(FriendlyByteBuf bytes) {
            return new PlayerCrossing(bytes.readResourceLocation(), ServerboundMovePlayerPacket.PosRot.read(bytes));
        }

        private void write(FriendlyByteBuf bytes) {
            bytes.writeResourceLocation(dimension);
            anchor.write(bytes);
        }

        private void move(Supplier<NetworkEvent.Context> supplier) {
            var context = supplier.get();
            context.setPacketHandled(true);
            var player = context.getSender();
            if (player == null || player.isChangingDimension()) return;
            var level = player.serverLevel();
            var layout = of(level);
            if (layout == null || !dimension.equals(level.dimension().location())) return;
            var connection = player.connection;
            var movement = (PlanetMovementAccess)connection;
            if (movement.cubism$pendingTeleport() != null) return;
            // Check the input in its original face before deriving any turn on the server.
            connection.handleMovePlayer(anchor);
            if (movement.cubism$pendingTeleport() != null || !connection.isAcceptingMessages()) return;
            var turn = PlanetCrossing.playerTurn(layout, player);
            if (turn == null) {
                connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
                return;
            }
            turn.apply(false);
            connection.resetPosition();
            level.getChunkSource().move(player);
        }
    }

    @Nullable
    public static PlanetLayout of(Level level) {
        if (level instanceof ServerLevel server) {
            var source = server.getChunkSource();
            return source != null && source.getGenerator() instanceof PlanetGenerator planet ? planet.layout() : null;
        }
        return client.get(level.dimension().location());
    }

    /** Create stores only a dimension key on its railway graph nodes. */
    @Nullable
    public static PlanetLayout forDimension(net.minecraft.resources.ResourceKey<Level> dimension) {
        if (net.minecraftforge.fml.util.thread.EffectiveSide.get().isServer()) {
            var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            var level = server == null ? null : server.getLevel(dimension);
            return level == null ? null : of(level);
        }
        return client.get(dimension.location());
    }

    public static ResourceLocation shaderDimension(ResourceLocation dimension) {
        var layout = client.get(dimension);
        return layout == null ? dimension : layout.mirrorSource().orElse(dimension);
    }

    public static void clearClient() {
        client = Map.of();
        destinations = Set.of();
        clientSurfaces.clear();
    }

    @Nullable
    public static OrbitalSurface surface(Level level) {
        return clientSurfaces.get(level.dimension().location());
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var maps = surfaces.remove(level);
            if (maps != null) maps.closed = true;
        }
    }

    @SubscribeEvent
    public static void changedLevel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sendSurface(player);
    }

    @SubscribeEvent
    public static void respawned(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sendSurface(player);
    }

    private static void sendSurface(ServerPlayer player) {
        var level = player.serverLevel();
        var layout = of(level);
        if (layout == null) return;
        var maps = surfaces.computeIfAbsent(level, key -> new OrbitalMaps(key, layout));
        if (!maps.detailed.isDone()) sendWhenReady(player, level, maps, maps.preview);
        sendWhenReady(player, level, maps, maps.detailed);
    }

    private static final class OrbitalMaps {
        volatile boolean closed;
        final CompletableFuture<OrbitalSurface> preview;
        final CompletableFuture<OrbitalSurface> detailed;

        OrbitalMaps(ServerLevel level, PlanetLayout layout) {
            var worker = net.minecraft.Util.backgroundExecutor();
            preview = CompletableFuture.supplyAsync(() -> sample(level, layout, 1), worker);
            detailed = preview.thenApplyAsync(first -> sample(level, layout, OrbitalSurface.SIDE), worker);
        }

        private OrbitalSurface sample(ServerLevel level, PlanetLayout layout, int samples) {
            long start = System.nanoTime();
            var map = OrbitalSurface.sample(level, layout, samples, () -> closed);
            LogUtils.getLogger().info("Sampled {}x{} orbital surface per face for {} in {} ms", samples,
                samples, level.dimension().location(), (System.nanoTime() - start) / 1_000_000);
            return map;
        }
    }

    private static void sendWhenReady(ServerPlayer player, ServerLevel level, OrbitalMaps maps,
                                     CompletableFuture<OrbitalSurface> result) {
        var server = level.getServer();
        result.whenCompleteAsync((surface, error) -> {
            if (surfaces.get(level) != maps) return;
            if (error != null) {
                surfaces.remove(level);
                LogUtils.getLogger().error("Sampling orbital surface for {}", level.dimension().location(), error);
                return;
            }
            if (result == maps.preview && maps.detailed.isDone() && !maps.detailed.isCompletedExceptionally()) return;
            if (server.getPlayerList().getPlayer(player.getUUID()) == player && player.serverLevel() == level) {
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SurfacePacket(level.dimension().location(), surface));
            }
        }, server);
    }

    private record SurfacePacket(ResourceLocation dimension, OrbitalSurface surface) {
        void write(FriendlyByteBuf buf) {
            buf.writeResourceLocation(dimension);
            surface.write(buf);
        }

        static SurfacePacket read(FriendlyByteBuf buf) {
            return new SurfacePacket(buf.readResourceLocation(), OrbitalSurface.read(buf));
        }

        void install(Supplier<NetworkEvent.Context> context) {
            if (client.containsKey(dimension)) clientSurfaces.put(dimension, surface);
            context.get().setPacketHandled(true);
        }
    }

    public static void syncLayouts(ServerPlayer player) {
        var layouts = new HashMap<ResourceLocation, PlanetLayout>();
        for (ServerLevel level : player.serverLevel().getServer().getAllLevels()) {
            PlanetLayout layout = of(level);
            if (layout != null) layouts.put(level.dimension().location(), layout);
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Snapshot(layouts, PendingPlanets.ids(player.serverLevel().getServer())));
    }

    @SubscribeEvent
    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sendSurface(player);
    }

    public static Set<ResourceLocation> clientDestinations() {
        return destinations;
    }

    private record Snapshot(Map<ResourceLocation, PlanetLayout> layouts, Set<ResourceLocation> pending) {
        void write(FriendlyByteBuf buf) {
            buf.writeMap(layouts, FriendlyByteBuf::writeResourceLocation,
                (buffer, layout) -> {
                    buffer.writeVarInt(layout.diameterChunks());
                    buffer.writeVarInt(layout.rounding());
                    buffer.writeOptional(layout.mirrorSource(), FriendlyByteBuf::writeResourceLocation);
                });
            buf.writeCollection(pending, FriendlyByteBuf::writeResourceLocation);
        }

        static Snapshot read(FriendlyByteBuf buf) {
            return new Snapshot(buf.readMap(FriendlyByteBuf::readResourceLocation,
                buffer -> new PlanetLayout(buffer.readVarInt(), buffer.readVarInt(),
                    buffer.readOptional(FriendlyByteBuf::readResourceLocation))),
                buf.readCollection(HashSet::new, FriendlyByteBuf::readResourceLocation));
        }

        void install(Supplier<NetworkEvent.Context> context) {
            client = Map.copyOf(layouts);
            var ids = new HashSet<>(pending);
            ids.addAll(layouts.keySet());
            destinations = Set.copyOf(ids);
            LogUtils.getLogger().debug("Received planet layouts {}", layouts);
            context.get().setPacketHandled(true);
        }
    }
}
