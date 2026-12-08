package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PlanetUsePacketMixin {
    @Shadow public ServerPlayer player;

    @ModifyArg(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;testPlayerCanReach(Lnet/minecraft/core/BlockPos;)Z", remap = false))
    private BlockPos cubism$vanillaReach(BlockPos pos) {
        return cubism$viewPosition(pos);
    }

    @ModifyArg(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;canReach(Lnet/minecraft/core/BlockPos;D)Z", remap = false))
    private BlockPos cubism$forgeReach(BlockPos pos) {
        return cubism$viewPosition(pos);
    }

    @ModifyArg(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerPlayer;canReachRaw(Lnet/minecraft/core/BlockPos;D)Z", remap = false))
    private BlockPos cubism$rawReach(BlockPos pos) {
        return cubism$viewPosition(pos);
    }

    @Unique
    private BlockPos cubism$viewPosition(BlockPos pos) {
        var layout = PlanetLayouts.of(player.level());
        return layout == null ? pos : BlockPos.containing(PlanetInteraction.inPlayerFrame(layout, player, Vec3.atCenterOf(pos)));
    }

    // Protection, Forge events, item use and the response packets all receive the same owner.
    @Redirect(method = "handleUseItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/protocol/game/ServerboundUseItemOnPacket;getHitResult()Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult cubism$canonicalHit(ServerboundUseItemOnPacket packet) {
        return PlanetInteraction.owner(player, packet.getHitResult());
    }
}
