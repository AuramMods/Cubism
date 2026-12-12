package dev.cubism.mixin;

import dev.cubism.worldgen.PlanetGenerator;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerLevel.class)
public abstract class PlanetCustomSpawnerMixin {
    // Vanilla supplies the phantom spawner only to the Overworld.
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static List<CustomSpawner> cubism$planetPhantoms(List<CustomSpawner> spawners, MinecraftServer server,
            Executor executor, LevelStorageSource.LevelStorageAccess storage, ServerLevelData data,
            ResourceKey<Level> key, LevelStem stem) {
        if (!(stem.generator() instanceof PlanetGenerator) || !stem.type().value().hasSkyLight()
                || spawners.stream().anyMatch(PhantomSpawner.class::isInstance)) return spawners;
        var result = new ArrayList<>(spawners);
        result.add(new PhantomSpawner());
        return result;
    }
}
