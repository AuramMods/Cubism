package dev.cubism.mixin;

import java.util.List;
import net.minecraft.network.Connection;
import net.minecraftforge.network.HandshakeHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HandshakeHandler.class, remap = false)
public abstract class LocalHandshakeMixin {
    @Shadow @Final private Connection manager;
    @Shadow private List<?> messageList;
    @Shadow private int packetPosition;

    @Inject(method = "tickServer", at = @At(value = "INVOKE",
        target = "Ljava/util/List;removeIf(Ljava/util/function/Predicate;)Z", shift = At.Shift.AFTER), cancellable = true)
    private void cubism$finishLocalLoginPackets(CallbackInfoReturnable<Boolean> callback) {
        // Forge 47.4.10 can finish one packet early. Missing the mod list replaces the integrated server's file configs.
        if (manager.isMemoryConnection() && packetPosition < messageList.size()) callback.setReturnValue(false);
    }
}
