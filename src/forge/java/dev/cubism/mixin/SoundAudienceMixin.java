package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetInteraction;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class SoundAudienceMixin {
    @Shadow @Final private MinecraftServer server;
    @Shadow @Final private List<ServerPlayer> players;

    @Inject(method = "broadcast(Lnet/minecraft/world/entity/player/Player;DDDDLnet/minecraft/resources/ResourceKey;Lnet/minecraft/network/protocol/Packet;)V",
        at = @At("HEAD"), cancellable = true)
    private void cubism$deliverFoldedSound(@Nullable Player excluded, double x, double y, double z, double radius,
                                           ResourceKey<Level> dimension, Packet<?> packet, CallbackInfo callback) {
        if (!(packet instanceof ClientboundSoundPacket || packet instanceof ClientboundSoundEntityPacket)) return;
        var level = server.getLevel(dimension);
        var layout = level == null ? null : PlanetLayouts.of(level);
        if (layout == null) return;

        var source = new Vec3(x, y, z);
        double rangeSquared = radius * radius;
        for (var player : players) {
            if (player == excluded || player.level() != level) continue;
            var local = PlanetInteraction.inPlayerFrame(layout, player, source);
            if (player.distanceToSqr(local) < rangeSquared) player.connection.send(packet);
        }
        callback.cancel();
    }
}
