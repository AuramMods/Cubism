package dev.cubism;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import dev.cubism.compat.sable.PlanetSubLevels;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.worldgen.FlatPlanetGenerator;
import dev.cubism.worldgen.NoisePlanetGenerator;
import dev.cubism.worldgen.PlanetGenerator;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntBinaryOperator;
import java.util.function.LongConsumer;
import java.util.function.LongFunction;
import java.util.function.LongUnaryOperator;
import java.util.function.ToDoubleBiFunction;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import org.joml.Matrix4dc;

@Mod(Cubism.ID)
public final class Cubism {
    public static final String ID = "cubism";
    private static final DeferredRegister<Codec<? extends ChunkGenerator>> GENERATORS =
        DeferredRegister.create(Registries.CHUNK_GENERATOR, ID);

    public static final ForgeConfigSpec.BooleanValue EDGE_CAMERA_TILT;
    private static final ForgeConfigSpec CLIENT_CONFIG;

    static {
        var builder = new ForgeConfigSpec.Builder();
        EDGE_CAMERA_TILT = builder.define("edgeCameraTilt", true);
        CLIENT_CONFIG = builder.build();
    }

    public Cubism() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CLIENT_CONFIG);
        PlanetLayouts.register();
        if (ModList.get().isLoaded("sable")) PlanetSubLevels.register();
        GENERATORS.register("flat_planet_v1", () -> FlatPlanetGenerator.CODEC);
        GENERATORS.register("noise_planet_v1", () -> NoisePlanetGenerator.CODEC);
        GENERATORS.register("noise_planet_v2", () -> NoisePlanetGenerator.FOLDED_CODEC);
        GENERATORS.register("noise_planet_v3", () -> NoisePlanetGenerator.ROUNDED_SEA_CODEC);
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        GENERATORS.register(bus);
        bus.addListener(this::connectVoxy);
        bus.addListener(this::connectFields);
        bus.addListener(this::connectPortals);
    }

    private void connectPortals(InterModEnqueueEvent event) {
        Function<ResourceKey<Level>, List<Pair<AABB, Matrix4dc>>> frames = dimension -> {
            var layout = PlanetLayouts.forDimension(dimension);
            return layout == null ? List.of() :
                layout.storageFrames(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
        };
        InterModComms.sendTo("optics_portals", "cubism_portal_storage_frames_v1", () -> frames);
    }

    private void connectFields(InterModEnqueueEvent event) {
        Function<Level, UnaryOperator<Vec3>> frames = level -> {
            var layout = PlanetLayouts.of(level);
            return layout == null ? null : layout::fieldPosition;
        };
        Function<ChunkGenerator, IntBinaryOperator> floor = generator -> generator instanceof NoisePlanetGenerator planet
            ? planet.layout()::firstOwnedY : null;
        InterModComms.sendTo("auram", "cubism_noise_column_floor_v1", () -> floor);
        InterModComms.sendTo("auram", "cubism_field_position_v1", () -> frames);
    }

    private void connectVoxy(InterModEnqueueEvent event) {
        Function<ChunkGenerator, String> encoding = generator -> generator instanceof PlanetGenerator planet
            ? "cubism:folded_v2/" + planet.layout().diameterChunks() : null;
        Function<ChunkGenerator, LongFunction<LongUnaryOperator>> owners = generator ->
            generator instanceof PlanetGenerator planet ? planet.layout()::seamSection : null;
        Function<ChunkGenerator, BiConsumer<BlockPos, LongConsumer>> images = generator ->
            generator instanceof PlanetGenerator planet ? planet.layout()::paddedColumns : null;
        Function<ChunkGenerator, BiConsumer<Long, LongConsumer>> sections = generator ->
            generator instanceof PlanetGenerator planet ? planet.layout()::paddedSections : null;
        Function<ChunkGenerator, ToDoubleBiFunction<Vec3, AABB>> distance = generator ->
            generator instanceof PlanetGenerator planet ? planet.layout()::sectionDistanceSqr : null;
        BiFunction<ServerLevel, Vec3, Map<AABB, Vec3>> terrainViews = (level, observer) -> {
            var layout = PlanetLayouts.of(level);
            return layout == null ? null : layout.terrainViews(level, observer);
        };
        InterModComms.sendTo("voxy", "cubism_padded_sections_v1", () -> sections);
        InterModComms.sendTo("voxy", "cubism_padded_columns_v1", () -> images);
        InterModComms.sendTo("voxy", "cubism_cache_encoding_v1", () -> encoding);
        InterModComms.sendTo("voxy", "cubism_section_owners_v1", () -> owners);
        InterModComms.sendTo("voxy", "cubism_section_distance_v1", () -> distance);
        InterModComms.sendTo("voxy", "cubism_terrain_views_v1", () -> terrainViews);
    }
}
