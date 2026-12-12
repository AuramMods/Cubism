package dev.cubism.mixin;

import dev.cubism.network.PlanetLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class BlockDestructionAudienceMixin {
    @Inject(method = "destroyBlockProgress", at = @At("HEAD"), cancellable = true)
    private void cubism$sendAcrossFold(int breaker, BlockPos pos, int progress, CallbackInfo callback) {
        var level = (ServerLevel)(Object)this;
        var layout = PlanetLayouts.of(level);
        if (layout == null) return;

        var face = layout.region(pos.getX(), pos.getZ());
        // Sable's plot blocks have their own viewer range and are outside the terrain strips.
        if (face == null) return;
        callback.cancel();
        var origin = Vec3.atLowerCornerOf(pos);
        var packet = new ClientboundBlockDestructionPacket(breaker, pos, progress);
        for (var player : level.players()) {
            if (player.getId() == breaker) continue;
            var viewer = layout.inFrame(face, player.position());
            if (viewer.distanceToSqr(origin) < 1024) player.connection.send(packet);
        }
    }
}
