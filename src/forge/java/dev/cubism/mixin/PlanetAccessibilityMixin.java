package dev.cubism.mixin;

import dev.cubism.Cubism;
import java.util.Arrays;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.AccessibilityOptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AccessibilityOptionsScreen.class)
public abstract class PlanetAccessibilityMixin {
    @Inject(method = "options", at = @At("RETURN"), cancellable = true)
    private static void cubism$edgeTilt(Options options, CallbackInfoReturnable<OptionInstance<?>[]> callback) {
        var original = callback.getReturnValue();
        var extended = Arrays.copyOf(original, original.length + 1);
        extended[original.length] = OptionInstance.createBoolean("options.cubism.edgeCameraTilt",
            OptionInstance.cachedConstantTooltip(Component.translatable("options.cubism.edgeCameraTilt.tooltip")),
            Cubism.EDGE_CAMERA_TILT.get(), value -> {
                Cubism.EDGE_CAMERA_TILT.set(value);
                Cubism.EDGE_CAMERA_TILT.save();
            });
        callback.setReturnValue(extended);
    }
}
