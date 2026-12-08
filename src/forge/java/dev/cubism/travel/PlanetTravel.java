package dev.cubism.travel;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.cubism.Cubism;
import dev.cubism.network.PlanetLayouts;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetTravel {
    private static final String RETURN = "cubism_return";
    private PlanetTravel() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cubism").requires(source -> source.hasPermission(2))
            .then(Commands.literal("enter").then(Commands.argument("planet", DimensionArgument.dimension())
                .executes(ctx -> enter(ctx.getSource(), DimensionArgument.getDimension(ctx, "planet")))))
            .then(Commands.literal("return").executes(ctx -> leave(ctx.getSource()))));
    }

    private static int enter(CommandSourceStack source, ServerLevel target) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (PlanetLayouts.of(target) == null) throw error("This dimension has no planet generator.");
        if (PlanetLayouts.of(player.serverLevel()) != null) throw error("Return from this planet before entering another.");
        target.getChunkAt(BlockPos.ZERO);
        BlockPos landing = target.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.ZERO);
        if (landing.getY() <= target.getMinBuildHeight()) throw error("The upper face has no landing surface.");
        Vec3 pos = Vec3.atBottomCenterOf(landing);
        if (!safe(player, target, pos)) throw error("The upper-face landing site is obstructed or hazardous.");
        CompoundTag origin = new CompoundTag();
        origin.putString("level", player.level().dimension().location().toString());
        origin.putDouble("x", player.getX());
        origin.putDouble("y", player.getY());
        origin.putDouble("z", player.getZ());
        origin.putFloat("yaw", player.getYRot());
        origin.putFloat("pitch", player.getXRot());
        ServerLevel previous = player.serverLevel();
        move(player, target, pos, player.getYRot(), player.getXRot());
        if (player.serverLevel() == previous) throw error("Planet travel was cancelled.");
        persistent(player).put(RETURN, origin);
        return 1;
    }

    private static int leave(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        CompoundTag data = persistent(player);
        if (!data.contains(RETURN, Tag.TAG_COMPOUND)) throw error("This player has no saved return point.");
        CompoundTag origin = data.getCompound(RETURN);
        ResourceLocation key = ResourceLocation.tryParse(origin.getString("level"));
        ServerLevel level = key == null ? null : source.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, key));
        if (level == null) throw error("The saved return dimension is unavailable.");
        Vec3 pos = new Vec3(origin.getDouble("x"), origin.getDouble("y"), origin.getDouble("z"));
        level.getChunkAt(BlockPos.containing(pos));
        Vec3 landing = returnLanding(player, level, pos);
        if (landing == null) throw error("No safe landing was found near the saved return point.");
        move(player, level, landing, origin.getFloat("yaw"), origin.getFloat("pitch"));
        if (player.serverLevel() != level) throw error("Return travel was cancelled.");
        data.remove(RETURN);
        return 1;
    }

    private static Vec3 returnLanding(ServerPlayer player, ServerLevel level, Vec3 original) {
        if (safe(player, level, original)) return original;
        for (BlockPos candidate : BlockPos.withinManhattan(BlockPos.containing(original), 4, 4, 4)) {
            Vec3 pos = Vec3.atBottomCenterOf(candidate);
            if (safe(player, level, pos)) return pos;
        }
        // Dimension rules may disable flight. Land below an airborne departure point.
        for (int y = BlockPos.containing(original).getY() - 1; y > level.getMinBuildHeight(); y--) {
            Vec3 below = new Vec3(original.x, y, original.z);
            if (safe(player, level, below)) return below;
        }
        return null;
    }

    private static boolean safe(ServerPlayer player, ServerLevel level, Vec3 pos) {
        BlockPos feet = BlockPos.containing(pos);
        var box = player.getBoundingBox().move(pos.subtract(player.position()));
        if (!level.getWorldBorder().isWithinBounds(box) || box.minY < level.getMinBuildHeight()
            || box.maxY > level.getMaxBuildHeight() || !level.noCollision(player, box)
            || level.containsAnyLiquid(box)) return false;
        if (player.getAbilities().flying) return true;
        return !level.noCollision(player, box.move(0, -0.0625, 0))
            && !level.getBlockState(feet.below()).isBurning(level, feet.below());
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
