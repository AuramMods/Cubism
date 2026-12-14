package dev.cubism.worldgen;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import dev.cubism.Cubism;
import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import java.nio.file.Files;
import java.util.Optional;
import net.minecraft.FileUtil;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Cubism.ID)
public final class PlanetMirror {
    private PlanetMirror() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cubism")
            .then(Commands.literal("mirror").requires(PlanetMirror::canWritePack)
                .then(Commands.argument("source", DimensionArgument.dimension())
                    .then(Commands.argument("destination", ResourceLocationArgument.id())
                        .then(Commands.argument("diameter", IntegerArgumentType.integer(7, 62500))
                            .executes(ctx -> create(ctx, PlanetLayout.TERRAIN_ROUNDING))
                            .then(Commands.argument("rounding", IntegerArgumentType.integer(1, 128))
                                .executes(ctx -> create(ctx, IntegerArgumentType.getInteger(ctx, "rounding")))))))));
    }

    private static boolean canWritePack(CommandSourceStack source) {
        return source.hasPermission(4) || source.hasPermission(2) && source.getEntity() instanceof ServerPlayer player
            && source.getServer().isSingleplayerOwner(player.getGameProfile());
    }

    private static int create(CommandContext<CommandSourceStack> ctx, int rounding) throws CommandSyntaxException {
        var source = ctx.getSource();
        var server = source.getServer();
        if (PendingPlanets.waiting(server, ctx.getArgument("source", ResourceLocation.class))) {
            return fail(source, "Choose the original dimension as the source.");
        }
        var level = DimensionArgument.getDimension(ctx, "source");
        var generator = level.getChunkSource().getGenerator();
        var id = ResourceLocationArgument.getId(ctx, "destination");
        int diameter = IntegerArgumentType.getInteger(ctx, "diameter");
        if (generator instanceof PlanetGenerator) return fail(source, "Choose the original dimension as the source.");
        if (rounding > diameter * 8) return fail(source, "Rounding exceeds the face radius of " + diameter * 8 + " blocks.");
        if (generator instanceof FlatLevelSource && rounding != PlanetLayout.TERRAIN_ROUNDING) {
            return fail(source, "Flat layers have square edges. Omit rounding or choose a noise dimension.");
        }
        if (FileUtil.decomposePath(id.getNamespace()).error().isPresent() || FileUtil.decomposePath(id.getPath()).error().isPresent()) {
            return fail(source, "Invalid dimension path " + id);
        }
        var key = ResourceKey.create(Registries.DIMENSION, id);
        var root = server.getWorldPath(LevelResource.ROOT);
        if (server.getLevel(key) != null || Files.exists(DimensionType.getStorageFolder(key, root))) {
            return fail(source, "Dimension or saved terrain already exists for " + id + ". Choose a fresh ID.");
        }
        var layout = new PlanetLayout(diameter, rounding, Optional.of(level.dimension().location()));
        boolean approximate = !(generator instanceof NoiseBasedChunkGenerator || generator instanceof FlatLevelSource);
        try {
            var stem = new LevelStem(level.dimensionTypeRegistration(), mirror(level, layout));
            var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
            var json = LevelStem.CODEC.encodeStart(ops, stem).getOrThrow(false, LogUtils.getLogger()::error);
            LevelStem.CODEC.parse(ops, json).getOrThrow(false, LogUtils.getLogger()::error);
            if (Files.exists(PlanetPack.path(server.getWorldPath(LevelResource.DATAPACK_DIR), id))
                    || !PendingPlanets.of(server).add(id, json.toString())) {
                return fail(source, "A mirror for " + id + " already exists. Choose a fresh ID.");
            }
        } catch (RuntimeException e) {
            LogUtils.getLogger().error("Creating planet {} from {}", id, level.dimension().location(), e);
            return fail(source, "Could not create " + id + ". " + e.getMessage());
        }
        server.getPlayerList().getPlayers().forEach(PlanetLayouts::syncLayouts);
        String terrain = approximate ? "Source biomes on Overworld terrain, custom structures omitted. " : "";
        source.sendSuccess(() -> Component.literal("Created " + id + " from " + level.dimension().location()
            + " with " + diameter + " chunks per face edge. " + terrain + "Ready for dimension travel."), true);
        return 1;
    }

    private static ChunkGenerator mirror(ServerLevel level, PlanetLayout layout) {
        var original = level.getChunkSource().getGenerator();
        if (original instanceof FlatLevelSource flat) {
            // Vanilla replaces non-solid layers with null once decoration owns their placement.
            var settings = flat.settings();
            var copy = settings.withBiomeAndLayers(settings.getLayersInfo(), settings.structureOverrides(), settings.getBiome());
            return new FlatPlanetGenerator(copy, layout, PlanetLayout.Face.UP, false);
        }
        if (original instanceof NoiseBasedChunkGenerator noise) {
            return NoisePlanetGenerator.mirror(noise.getBiomeSource(), noise.generatorSettings(), layout, false);
        }
        // Generators such as Twilight Forest construct terrain outside their wrapped noise router.
        var settings = level.registryAccess().registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        return NoisePlanetGenerator.mirror(original.getBiomeSource(), settings, layout, true);
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }
}
