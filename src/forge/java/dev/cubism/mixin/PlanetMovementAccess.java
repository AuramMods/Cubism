package dev.cubism.mixin;

import javax.annotation.Nullable;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerGamePacketListenerImpl.class)
public interface PlanetMovementAccess {
    @Accessor("awaitingPositionFromClient")
    @Nullable Vec3 cubism$pendingTeleport();
}
