package dev.cubism.network;

import com.mojang.logging.LogUtils;
import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.worldgen.FlatPlanetGenerator;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetLayouts {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(Cubism.ID, "planet_layouts"), () -> VERSION, VERSION::equals, VERSION::equals);
    private static volatile Map<ResourceLocation, PlanetLayout> client = Map.of();

    private PlanetLayouts() {}

    public static void register() {
        CHANNEL.messageBuilder(Snapshot.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(Snapshot::write).decoder(Snapshot::read).consumerMainThread(Snapshot::install).add();
    }

    @Nullable
    public static PlanetLayout of(Level level) {
        if (level instanceof ServerLevel server) {
            var source = server.getChunkSource();
            return source != null && source.getGenerator() instanceof FlatPlanetGenerator planet ? planet.layout() : null;
        }
        return client.get(level.dimension().location());
    }

    public static void clearClient() {
        client = Map.of();
    }

    @SubscribeEvent
    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var layouts = new HashMap<ResourceLocation, PlanetLayout>();
        for (ServerLevel level : player.serverLevel().getServer().getAllLevels()) {
            PlanetLayout layout = of(level);
            if (layout != null) layouts.put(level.dimension().location(), layout);
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Snapshot(layouts));
    }

    private record Snapshot(Map<ResourceLocation, PlanetLayout> layouts) {
        void write(FriendlyByteBuf buf) {
            buf.writeMap(layouts, FriendlyByteBuf::writeResourceLocation,
                (buffer, layout) -> buffer.writeVarInt(layout.diameterChunks()));
        }

        static Snapshot read(FriendlyByteBuf buf) {
            return new Snapshot(buf.readMap(FriendlyByteBuf::readResourceLocation,
                buffer -> new PlanetLayout(buffer.readVarInt())));
        }

        void install(Supplier<NetworkEvent.Context> context) {
            client = Map.copyOf(layouts);
            LogUtils.getLogger().debug("Received planet layouts {}", layouts);
            context.get().setPacketHandled(true);
        }
    }
}
