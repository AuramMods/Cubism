package dev.cubism.travel;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.worldgen.PlanetGenerator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetTravel {
    private static final String RETURN = "cubism_return";
    private static final String END_RETURN = "cubism_end_return";
    private static final String PREPARING_PLANET = "Preparing the planet landing site…";
    private record LandingSite(ServerLevel level, ChunkPos chunk, boolean prepareTerrain) {
        LandingSite(ServerLevel level, ChunkPos chunk) {
            this(level, chunk, false);
        }

        int ticketRadius() {
            return prepareTerrain ? 2 : 1;
        }

        boolean ready() {
            var chunks = level.getChunkSource();
            for (int z = chunk.z - 1; z <= chunk.z + 1; z++) {
                for (int x = chunk.x - 1; x <= chunk.x + 1; x++) {
                    // ChunkMap sends ticking chunks. Meshing the landing also needs its neighbors.
                    if (prepareTerrain ? !chunks.isPositionTicking(ChunkPos.asLong(x, z))
                            : chunks.getChunkNow(x, z) == null) return false;
                }
            }
            return true;
        }
    }
    @FunctionalInterface
    private interface Landing {
        void arrive() throws CommandSyntaxException;
    }
    private record Arrival(LandingSite site, Landing landing) {
        void release(ServerPlayer player) {
            site.level.getChunkSource().removeRegionTicket(ARRIVAL, site.chunk, site.ticketRadius(), player.getUUID());
        }
    }
    private static final TicketType<UUID> ARRIVAL = TicketType.create("cubism_arrival", UUID::compareTo);
    private static final Map<ServerPlayer, Arrival> pending = new HashMap<>();
    private PlanetTravel() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cubism")
            .then(Commands.literal("enter").requires(source -> source.hasPermission(2))
                .then(Commands.argument("planet", DimensionArgument.dimension())
                    .executes(ctx -> enter(ctx.getSource(), DimensionArgument.getDimension(ctx, "planet")))))
            // Brigadier checks requirements before an execute-as redirect supplies the player.
            .then(Commands.literal("return").executes(ctx -> leave(ctx.getSource()))));
    }

    private static int enter(CommandSourceStack source, ServerLevel target) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!(target.getChunkSource().getGenerator() instanceof PlanetGenerator planet)) throw error("This dimension has no planet generator.");
        if (PlanetLayouts.of(player.serverLevel()) != null) throw error("Return from this planet before entering another.");
        var chunk = planet.arrivalChunk();
        return prepare(player, new LandingSite(target, chunk, true), () -> land(player, target, chunk), PREPARING_PLANET);
    }

    private static int prepare(ServerPlayer player, LandingSite site, Landing landing, String message) throws CommandSyntaxException {
        if (site.ready()) {
            cancelArrival(player);
            landing.arrive();
            return 1;
        }
        Arrival previous = pending.get(player);
        if (previous == null || !previous.site.equals(site)) {
            cancelArrival(player);
            site.level.getChunkSource().addRegionTicket(ARRIVAL, site.chunk, site.ticketRadius(), player.getUUID());
        }
        pending.put(player, new Arrival(site, landing));
        player.sendSystemMessage(Component.literal(message));
        return 1;
    }

    @SubscribeEvent
    public static void ready(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || pending.isEmpty()) return;
        // The connection restores its movement baseline after the nested player tick.
        for (ServerPlayer player : List.copyOf(pending.keySet())) arriveIfReady(player);
    }

    private static void arriveIfReady(ServerPlayer player) {
        Arrival arrival = pending.get(player);
        if (arrival == null || !arrival.site.ready()) return;
        pending.remove(player);
        try {
            arrival.landing.arrive();
        } catch (CommandSyntaxException error) {
            player.sendSystemMessage(Component.literal(error.getRawMessage().getString()));
        } finally {
            arrival.release(player);
        }
    }

    private static void cancelArrival(ServerPlayer player) {
        Arrival arrival = pending.remove(player);
        if (arrival != null) arrival.release(player);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) cancelArrival(player);
    }

    @SubscribeEvent
    public static void changedLevel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            cancelArrival(player);
            if (event.getFrom() == Level.END) clearEndReturn(player);
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer player) cancelArrival(player);
        if (event.isWasDeath()) clearEndReturn(event.getEntity());
    }

    @SubscribeEvent
    public static void stop(ServerStoppingEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) cancelArrival(player);
    }

    private static void land(ServerPlayer player, ServerLevel target, ChunkPos chunk) throws CommandSyntaxException {
        Vec3 pos = findPlanetLanding(player, target, chunk);
        if (pos == null) throw error("No safe landing surface was found in the configured arrival chunk.");
        CompoundTag origin = departure(player, player.position());
        ServerLevel previous = player.serverLevel();
        move(player, target, pos, player.getYRot(), player.getXRot());
        if (player.serverLevel() == previous) throw error("Planet travel was cancelled.");
        persistent(player).put(RETURN, origin);
    }

    public static Entity crossEndPortal(Entity entity, ServerLevel target, BlockPos portal) {
        if (!(entity instanceof ServerPlayer player) || target.dimension() != Level.END
            || PlanetLayouts.of(player.serverLevel()) == null) return entity.changeDimension(target);
        var origin = departure(player, Vec3.atBottomCenterOf(portal));
        Entity moved = entity.changeDimension(target);
        if (player.serverLevel() == target) persistent(player).put(END_RETURN, origin);
        return moved;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void afterEndCredits(PlayerEvent.PlayerRespawnEvent event) {
        if (!event.isEndConquered() || !(event.getEntity() instanceof ServerPlayer player)) return;
        var data = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!data.contains(END_RETURN, Tag.TAG_COMPOUND)) return;
        var origin = data.getCompound(END_RETURN);
        data.remove(END_RETURN);
        var level = savedLevel(player, origin);
        if (level == null || !(level.getChunkSource().getGenerator() instanceof PlanetGenerator planet)) return;
        var pos = position(origin);
        try {
            prepare(player, new LandingSite(level, new ChunkPos(BlockPos.containing(pos))),
                () -> returnFromEnd(player, level, planet.arrivalChunk(), origin), "Preparing the planet portal return…");
        } catch (CommandSyntaxException error) {
            player.sendSystemMessage(Component.literal(error.getRawMessage().getString()));
        }
    }

    private static void returnFromEnd(ServerPlayer player, ServerLevel level, ChunkPos fallback, CompoundTag origin)
            throws CommandSyntaxException {
        var landing = nearbyLanding(player, level, position(origin), true);
        if (landing != null) {
            move(player, level, landing, origin.getFloat("yaw"), origin.getFloat("pitch"));
            return;
        }
        prepare(player, new LandingSite(level, fallback), () -> {
            var spawn = findPlanetLanding(player, level, fallback);
            // Vanilla has already restored the player at their usual spawn.
            if (spawn != null) move(player, level, spawn, origin.getFloat("yaw"), origin.getFloat("pitch"));
        }, PREPARING_PLANET);
    }

    private static void clearEndReturn(Player player) {
        player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).remove(END_RETURN);
    }

    private static CompoundTag departure(ServerPlayer player, Vec3 pos) {
        var origin = new CompoundTag();
        origin.putString("level", player.level().dimension().location().toString());
        origin.putDouble("x", pos.x);
        origin.putDouble("y", pos.y);
        origin.putDouble("z", pos.z);
        origin.putFloat("yaw", player.getYRot());
        origin.putFloat("pitch", player.getXRot());
        return origin;
    }

    private static ServerLevel savedLevel(ServerPlayer player, CompoundTag origin) {
        var key = ResourceLocation.tryParse(origin.getString("level"));
        return key == null ? null : player.serverLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, key));
    }

    private static Vec3 position(CompoundTag origin) {
        return new Vec3(origin.getDouble("x"), origin.getDouble("y"), origin.getDouble("z"));
    }

    private static Vec3 findPlanetLanding(ServerPlayer player, ServerLevel level, ChunkPos chunk) {
        if (level.dimensionType().hasCeiling()) {
            // The motion heightmap selects the top of the Nether roof. Search inside the playable band.
            int bottom = level.getMinBuildHeight() + 1;
            int top = Math.min(level.getMaxBuildHeight(), level.getMinBuildHeight() + level.dimensionType().logicalHeight()) - 3;
            int middle = Math.max(bottom, Math.min(top, PlanetLayout.SURFACE_Y));
            var center = new BlockPos(chunk.getMinBlockX(), middle, chunk.getMinBlockZ());
            for (var feet : BlockPos.withinManhattan(center, 15, Math.max(middle - bottom, top - middle), 15)) {
                if (feet.getY() < bottom || feet.getY() > top || !level.isEmptyBlock(feet)
                    || level.isEmptyBlock(feet.below())) continue;
                var landing = Vec3.atBottomCenterOf(feet);
                if (safe(player, level, landing, true)) return landing;
            }
            return null;
        }
        // Consider the nearest columns first, starting at the face center.
        for (int distance = 0; distance <= 30; distance++) {
            for (int x = Math.max(0, distance - 15); x <= Math.min(15, distance); x++) {
                var column = new BlockPos(chunk.getMinBlockX() + x, 0, chunk.getMinBlockZ() + distance - x);
                BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                if (feet.getY() <= level.getMinBuildHeight()) continue;
                Vec3 landing = Vec3.atBottomCenterOf(feet);
                if (safe(player, level, landing, true)) return landing;
            }
        }
        return null;
    }

    private static int leave(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (pending.containsKey(player)) {
            cancelArrival(player);
            player.sendSystemMessage(Component.literal("Cancelled planet travel."));
            return 1;
        }
        CompoundTag data = persistent(player);
        if (!data.contains(RETURN, Tag.TAG_COMPOUND)) throw error("This player has no saved return point.");
        CompoundTag origin = data.getCompound(RETURN);
        ServerLevel level = savedLevel(player, origin);
        if (level == null) throw error("The saved return dimension is unavailable.");
        Vec3 pos = position(origin);
        return prepare(player, new LandingSite(level, new ChunkPos(BlockPos.containing(pos))), () -> {
            Vec3 landing = returnLanding(player, level, pos);
            if (landing == null) throw error("No safe landing was found near the saved return point.");
            move(player, level, landing, origin.getFloat("yaw"), origin.getFloat("pitch"));
            if (player.serverLevel() != level) throw error("Return travel was cancelled.");
            data.remove(RETURN);
        }, "Preparing the saved return point…");
    }

    private static Vec3 returnLanding(ServerPlayer player, ServerLevel level, Vec3 original) {
        var nearby = nearbyLanding(player, level, original, false);
        if (nearby != null) return nearby;
        // Dimension rules may disable flight. Land below an airborne departure point.
        for (int y = BlockPos.containing(original).getY() - 1; y > level.getMinBuildHeight(); y--) {
            Vec3 below = new Vec3(original.x, y, original.z);
            if (safe(player, level, below, false)) return below;
        }
        return null;
    }

    private static Vec3 nearbyLanding(ServerPlayer player, ServerLevel level, Vec3 original, boolean requireGround) {
        if (safe(player, level, original, requireGround)) return original;
        for (BlockPos candidate : BlockPos.withinManhattan(BlockPos.containing(original), 4, 4, 4)) {
            Vec3 pos = Vec3.atBottomCenterOf(candidate);
            if (safe(player, level, pos, requireGround)) return pos;
        }
        return null;
    }

    private static boolean safe(ServerPlayer player, ServerLevel level, Vec3 pos, boolean requireGround) {
        BlockPos feet = BlockPos.containing(pos);
        var box = player.getBoundingBox().move(pos.subtract(player.position()));
        if (!level.getWorldBorder().isWithinBounds(box) || box.minY < level.getMinBuildHeight()
            || box.maxY > level.getMaxBuildHeight() || !level.noCollision(player, box)
            || level.containsAnyLiquid(box)) return false;
        if (unsafeBlock(player, level, feet) || unsafeBlock(player, level, feet.above())) return false;
        if (!requireGround && player.getAbilities().flying) return true;
        return !level.noCollision(player, box.move(0, -0.0625, 0))
            && !player.getType().isBlockDangerous(level.getBlockState(feet.below()))
            && !level.getBlockState(feet.below()).isBurning(level, feet.below());
    }

    private static boolean unsafeBlock(ServerPlayer player, ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return player.getType().isBlockDangerous(state) || state.is(Blocks.END_PORTAL)
            || state.is(Blocks.END_GATEWAY) || state.is(Blocks.NETHER_PORTAL);
    }

    private static void move(ServerPlayer player, ServerLevel level, Vec3 pos, float yaw, float pitch) {
        player.teleportTo(level, pos.x, pos.y, pos.z, yaw, pitch);
        if (player.serverLevel() == level) {
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            player.hurtMarked = true;
        }
    }

    private static CompoundTag persistent(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static CommandSyntaxException error(String message) {
        return new SimpleCommandExceptionType(Component.literal(message)).create();
    }
}
