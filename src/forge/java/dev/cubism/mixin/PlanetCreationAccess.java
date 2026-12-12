package dev.cubism.mixin;

import com.mojang.datafixers.util.Pair;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.WorldDataConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CreateWorldScreen.class)
public interface PlanetCreationAccess {
    @Invoker("getDataPackSelectionSettings")
    Pair<Path, PackRepository> cubism$packs(WorldDataConfiguration settings);

    @Invoker("applyNewPackConfig")
    void cubism$apply(PackRepository packs, WorldDataConfiguration settings, Consumer<WorldDataConfiguration> back);

    @Invoker("openDataPackSelectionScreen")
    void cubism$choosePacks(WorldDataConfiguration settings);
}
