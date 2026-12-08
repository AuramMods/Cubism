package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerLevel.class)
public abstract class ParticleAudienceMixin {
    @Redirect(method = "sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDDLnet/minecraft/network/protocol/Packet;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerToCenterThan(Lnet/minecraft/core/Position;D)Z"))
    private boolean cubism$inRange(BlockPos observer, Position source, double range, ServerPlayer player,
                                    boolean force, double x, double y, double z, Packet<?> packet) {
        var layout = PlanetLayouts.of(player.level());
        return observer.closerToCenterThan(layout == null ? source
            : PlanetInteraction.inPlayerFrame(layout, player, new Vec3(x, y, z)), range);
    }
}
