package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerPlayerGameMode.class)
public abstract class PlanetBreakReachMixin {
    @Shadow @Final protected ServerPlayer player;

    @ModifyArg(method = "handleBlockBreakAction", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayerGameMode;testPlayerCanReach(Lnet/minecraft/core/BlockPos;)Z", remap = false))
    private BlockPos cubism$vanillaReach(BlockPos pos) {
        return PlanetInteraction.reachPosition(player, pos);
    }

    @ModifyArg(method = "handleBlockBreakAction", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;canReach(Lnet/minecraft/core/BlockPos;D)Z", remap = false))
    private BlockPos cubism$forgeReach(BlockPos pos) {
        return PlanetInteraction.reachPosition(player, pos);
    }

    @ModifyArg(method = "handleBlockBreakAction", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;canReachRaw(Lnet/minecraft/core/BlockPos;D)Z", remap = false))
    private BlockPos cubism$rawReach(BlockPos pos) {
        return PlanetInteraction.reachPosition(player, pos);
    }

}
