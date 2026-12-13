package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlanetLoginMixin {
    // Oculus picks the initial shader programs while handling the login packet, before Forge syncs datapacks.
    @Inject(method = "placeNewPlayer", at = @At(value = "INVOKE", ordinal = 0, target =
        "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void cubism$sendLayoutsBeforeLogin(Connection connection, ServerPlayer player, CallbackInfo callback) {
        PlanetLayouts.syncLayouts(player);
    }
}
