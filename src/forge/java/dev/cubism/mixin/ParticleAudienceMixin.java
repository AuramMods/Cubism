package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetInteraction;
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
        at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 cubism$foldSource(double x, double y, double z, ServerPlayer player,
                                  boolean force, double sourceX, double sourceY, double sourceZ, Packet<?> packet) {
        // The distance check can also account for positions in a moving sublevel.
        var source = new Vec3(x, y, z);
        var layout = PlanetLayouts.of(player.level());
        return layout == null ? source : PlanetInteraction.inPlayerFrame(layout, player, source);
    }
}
