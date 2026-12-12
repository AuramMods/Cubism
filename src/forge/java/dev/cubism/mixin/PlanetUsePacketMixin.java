package dev.cubism.mixin;

import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PlanetUsePacketMixin {
    @Shadow public ServerPlayer player;

    @ModifyArg(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;testPlayerCanReach(Lnet/minecraft/core/BlockPos;)Z", remap = false))
    private BlockPos cubism$vanillaReach(BlockPos pos) {
        return PlanetInteraction.reachPosition(player, pos);
    }

    @ModifyArg(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;canReach(Lnet/minecraft/core/BlockPos;D)Z", remap = false))
    private BlockPos cubism$forgeReach(BlockPos pos) {
        return PlanetInteraction.reachPosition(player, pos);
    }

    @ModifyArg(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;canReachRaw(Lnet/minecraft/core/BlockPos;D)Z", remap = false))
    private BlockPos cubism$rawReach(BlockPos pos) {
        return PlanetInteraction.reachPosition(player, pos);
    }

    // Protection, Forge events, item use and the response packets all receive the same owner.
    @Redirect(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/protocol/game/ServerboundUseItemOnPacket;getHitResult()Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult cubism$canonicalHit(ServerboundUseItemOnPacket packet) {
        var hit = packet.getHitResult();
        var target = PlanetInteraction.foldedTarget(player.level(), hit.getBlockPos());
        return target == null ? hit : target.hit(hit);
    }

    @Redirect(method = "handlePlayerAction", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/server/level/ServerPlayerGameMode;handleBlockBreakAction(Lnet/minecraft/core/BlockPos;Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;Lnet/minecraft/core/Direction;II)V"))
    private void cubism$canonicalBreak(ServerPlayerGameMode mode, BlockPos pos, ServerboundPlayerActionPacket.Action action,
                                       Direction side, int maxHeight, int sequence) {
        var target = PlanetInteraction.foldedTarget(player.level(), pos);
        mode.handleBlockBreakAction(target == null ? pos : target.pos(), action,
            target == null ? side : target.direction(side), maxHeight, sequence);
    }
}
