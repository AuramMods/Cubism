package dev.cubism.mixin;

import dev.cubism.worldgen.PendingPlanets;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CommandSourceStack.class)
public abstract class PlanetCommandDimensionsMixin {
    @Inject(method = "levels", at = @At("RETURN"), cancellable = true)
    private void cubism$destinations(CallbackInfoReturnable<Set<ResourceKey<Level>>> callback) {
        var server = ((CommandSourceStack)(Object)this).getServer();
        if (!server.isSameThread() || server.overworld() == null) return;
        var ids = PendingPlanets.ids(server);
        if (ids.isEmpty()) return;
        var keys = new LinkedHashSet<>(callback.getReturnValue());
        for (var id : ids) keys.add(ResourceKey.create(Registries.DIMENSION, id));
        callback.setReturnValue(keys);
    }
}
