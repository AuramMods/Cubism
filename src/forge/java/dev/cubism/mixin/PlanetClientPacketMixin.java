package dev.cubism.mixin;

import dev.cubism.client.ShoulderView;
import dev.cubism.network.PlanetLayouts;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPacketListener.class)
public abstract class PlanetClientPacketMixin {
    @Unique private Runnable cubism$shoulderTurn;

    @Inject(method = "handleMovePlayer", at = @At("HEAD"))
    private void cubism$beforeCorrection(ClientboundPlayerPositionPacket packet, CallbackInfo callback) {
        // Shoulder Surfing applies the packet's body angles as soon as vanilla checks the main thread.
        var client = Minecraft.getInstance();
        if (!client.isSameThread() || !ModList.get().isLoaded("shouldersurfing")) return;
        cubism$shoulderTurn = ShoulderView.serverTurn(client.player, packet);
    }

    @Inject(method = "handleMovePlayer", at = @At("RETURN"))
    private void cubism$afterCorrection(ClientboundPlayerPositionPacket packet, CallbackInfo callback) {
        if (cubism$shoulderTurn == null) return;
        cubism$shoulderTurn.run();
        cubism$shoulderTurn = null;
    }

    @Inject(method = "levels", at = @At("RETURN"), cancellable = true)
    private void cubism$destinations(CallbackInfoReturnable<Set<ResourceKey<Level>>> callback) {
        var ids = PlanetLayouts.clientDestinations();
        if (ids.isEmpty() || callback.getReturnValue() == null) return;
        var keys = new LinkedHashSet<>(callback.getReturnValue());
        for (var id : ids) keys.add(ResourceKey.create(Registries.DIMENSION, id));
        callback.setReturnValue(keys);
    }
}
