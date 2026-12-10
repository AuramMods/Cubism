package dev.cubism.travel;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.cubism.Cubism;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.worldgen.PlanetGenerator;
import java.util.HashMap;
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
    private record Arrival(ServerLevel level, ChunkPos chunk) {}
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
        Arrival arrival = new Arrival(target, planet.arrivalChunk());
        if (target.getChunkSource().getChunkNow(arrival.chunk.x, arrival.chunk.z) == null) {
            if (!arrival.equals(pending.get(player))) {
                cancelArrival(player);
                target.getChunkSource().addRegionTicket(ARRIVAL, arrival.chunk, 1, player.getUUID());
                pending.put(player, arrival);
            }
            player.sendSystemMessage(Component.literal("Preparing the planet landing site…"));
            return 1;
        }
        cancelArrival(player);
        return land(player, arrival);
    }

    @SubscribeEvent
    public static void ready(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Arrival arrival = pending.get(player);
        if (arrival == null || arrival.level.getChunkSource().getChunkNow(arrival.chunk.x, arrival.chunk.z) == null) return;
        try {
            land(player, arrival);
        } catch (CommandSyntaxException error) {
            player.sendSystemMessage(Component.literal(error.getRawMessage().getString()));
        } finally {
            cancelArrival(player);
        }
    }

    private static void cancelArrival(ServerPlayer player) {
        Arrival arrival = pending.remove(player);
        if (arrival != null) arrival.level.getChunkSource().removeRegionTicket(ARRIVAL, arrival.chunk, 1, player.getUUID());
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

    private static int land(ServerPlayer player, Arrival arrival) throws CommandSyntaxException {
        ServerLevel target = arrival.level;
        Vec3 pos = findPlanetLanding(player, target, arrival.chunk);
        if (pos == null) throw error("No safe landing surface was found in the configured arrival chunk.");
        CompoundTag origin = departure(player, player.position());
        ServerLevel previous = player.serverLevel();
        move(player, target, pos, player.getYRot(), player.getXRot());
        if (player.serverLevel() == previous) throw error("Planet travel was cancelled.");
        persistent(player).put(RETURN, origin);
        return 1;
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
        level.getChunkAt(BlockPos.containing(pos));
        var landing = nearbyLanding(player, level, pos, true);
        if (landing == null) {
            var chunk = planet.arrivalChunk();
            level.getChunk(chunk.x, chunk.z);
            landing = findPlanetLanding(player, level, chunk);
        }
        // Vanilla has already restored the player at their usual spawn if the planet has no safe landing.
        if (landing != null) move(player, level, landing, origin.getFloat("yaw"), origin.getFloat("pitch"));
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
        // The arrival ticket guarantees this chunk. Search from the face center without generating neighbors.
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
        level.getChunkAt(BlockPos.containing(pos));
        Vec3 landing = returnLanding(player, level, pos);
        if (landing == null) throw error("No safe landing was found near the saved return point.");
        move(player, level, landing, origin.getFloat("yaw"), origin.getFloat("pitch"));
        if (player.serverLevel() != level) throw error("Return travel was cancelled.");
        data.remove(RETURN);
        return 1;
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
