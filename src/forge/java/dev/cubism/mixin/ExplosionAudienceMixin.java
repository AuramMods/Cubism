package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerLevel.class)
public abstract class ExplosionAudienceMixin {
    private static final String CUBISM_EXPLODE = "explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;";

    @Redirect(method = CUBISM_EXPLODE, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/server/level/ServerPlayer;distanceToSqr(DDD)D"))
    private double cubism$blastAudience(ServerPlayer player, double x, double y, double z) {
        var layout = PlanetLayouts.of(player.level());
        return layout == null ? player.distanceToSqr(x, y, z)
            : player.distanceToSqr(PlanetInteraction.inPlayerFrame(layout, player, new Vec3(x, y, z)));
    }

    @Redirect(method = CUBISM_EXPLODE, at = @At(value = "INVOKE", target =
        "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void cubism$blastPacket(ServerGamePacketListenerImpl connection, Packet<?> packet) {
        var player = connection.player;
        var layout = PlanetLayouts.of(player.level());
        if (!(packet instanceof ClientboundExplodePacket blast) || layout == null) {
            connection.send(packet);
            return;
        }
        var origin = PlanetInteraction.inPlayerFrame(layout, player, new Vec3(blast.getX(), blast.getY(), blast.getZ()));
        var center = BlockPos.containing(origin);
        // Off-strip blocks arrive as normal server block updates. The explosion packet writes byte offsets.
        var blocks = blast.getToBlow().stream().filter(pos -> cubism$offsetFits(pos.getX() - center.getX())
            && cubism$offsetFits(pos.getY() - center.getY()) && cubism$offsetFits(pos.getZ() - center.getZ())).toList();
        var kick = new Vec3(blast.getKnockbackX(), blast.getKnockbackY(), blast.getKnockbackZ());
        connection.send(new ClientboundExplodePacket(origin.x, origin.y, origin.z, blast.getPower(), blocks, kick));
    }

    @Unique
    private static boolean cubism$offsetFits(int offset) {
        return offset >= Byte.MIN_VALUE && offset <= Byte.MAX_VALUE;
    }
}
