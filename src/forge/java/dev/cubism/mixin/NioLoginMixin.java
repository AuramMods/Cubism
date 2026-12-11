package dev.cubism.mixin;

import io.netty.channel.Channel;
import io.netty.channel.ChannelConfig;
import io.netty.channel.socket.nio.NioSocketChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Connection.class)
public abstract class NioLoginMixin {
    @Shadow private Channel channel;

    @Redirect(method = "sendPacket", at = @At(value = "INVOKE", target =
        "Lio/netty/channel/ChannelConfig;setAutoRead(Z)Lio/netty/channel/ChannelConfig;", remap = false))
    private ChannelConfig cubism$deferLoginReadPause(ChannelConfig config, boolean enabled,
                                                    Packet<?> packet, PacketSendListener listener) {
        if (channel instanceof NioSocketChannel && ConnectionProtocol.getProtocolForPacket(packet) == ConnectionProtocol.LOGIN) {
            return config;
        }
        return config.setAutoRead(enabled);
    }

    @Redirect(method = "doSendPacket", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/network/Connection;setProtocol(Lnet/minecraft/network/ConnectionProtocol;)V"))
    private void cubism$switchLoginProtocolOnEventLoop(Connection connection, ConnectionProtocol protocol) {
        // Netty queues read-interest removal from other threads. Pause and switch on the same event loop
        // so a delayed removal cannot undo Forge's subsequent read enable.
        if (channel instanceof NioSocketChannel && protocol == ConnectionProtocol.LOGIN) {
            channel.config().setAutoRead(false);
        }
        connection.setProtocol(protocol);
    }
}
