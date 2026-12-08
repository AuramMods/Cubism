package dev.cubism;

import com.mojang.serialization.Codec;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.worldgen.FlatPlanetGenerator;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.LongConsumer;
import java.util.function.LongFunction;
import java.util.function.LongUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;

@Mod(Cubism.ID)
public final class Cubism {
    public static final String ID = "cubism";
    private static final DeferredRegister<Codec<? extends ChunkGenerator>> GENERATORS =
        DeferredRegister.create(Registries.CHUNK_GENERATOR, ID);

    public Cubism() {
        PlanetLayouts.register();
        GENERATORS.register("flat_planet_v1", () -> FlatPlanetGenerator.CODEC);
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        GENERATORS.register(bus);
        bus.addListener(this::connectVoxy);
    }

    private void connectVoxy(InterModEnqueueEvent event) {
        Function<ChunkGenerator, String> encoding = generator -> generator instanceof FlatPlanetGenerator planet
            ? "cubism:folded_v2/" + planet.layout().diameterChunks() : null;
        Function<ChunkGenerator, LongFunction<LongUnaryOperator>> owners = generator ->
            generator instanceof FlatPlanetGenerator planet ? planet.layout()::seamSection : null;
        Function<ChunkGenerator, BiConsumer<BlockPos, LongConsumer>> images = generator ->
            generator instanceof FlatPlanetGenerator planet ? planet.layout()::paddedColumns : null;
        Function<ChunkGenerator, BiConsumer<Long, LongConsumer>> sections = generator ->
            generator instanceof FlatPlanetGenerator planet ? planet.layout()::paddedSections : null;
        InterModComms.sendTo("voxy", "cubism_padded_sections_v1", () -> sections);
        InterModComms.sendTo("voxy", "cubism_padded_columns_v1", () -> images);
        InterModComms.sendTo("voxy", "cubism_cache_encoding_v1", () -> encoding);
        InterModComms.sendTo("voxy", "cubism_section_owners_v1", () -> owners);
    }
}
