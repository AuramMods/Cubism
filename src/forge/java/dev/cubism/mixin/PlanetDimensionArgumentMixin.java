package dev.cubism.mixin;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.cubism.worldgen.PendingPlanets;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DimensionArgument.class)
public abstract class PlanetDimensionArgumentMixin {
    // Resolve a real command target here. Background getLevel calls and tab completion must never wake a planet.
    @Inject(method = "getDimension", at = @At("HEAD"), cancellable = true)
    private static void cubism$resolve(CommandContext<CommandSourceStack> ctx, String name,
                                       CallbackInfoReturnable<ServerLevel> callback) throws CommandSyntaxException {
        var server = ctx.getSource().getServer();
        var id = ctx.getArgument(name, ResourceLocation.class);
        if (server.getLevel(ResourceKey.create(Registries.DIMENSION, id)) != null) return;
        var planet = PendingPlanets.open(server, id);
        if (planet != null) callback.setReturnValue(planet);
    }
}
