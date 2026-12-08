package dev.cubism;

import com.mojang.serialization.Codec;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.worldgen.FlatPlanetGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.fml.common.Mod;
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
        GENERATORS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
