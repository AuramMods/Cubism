package dev.cubism.mixin;

import dev.cubism.client.PlanetCreationScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$MoreTab")
public abstract class PlanetCreationTabMixin extends GridLayoutTab {
    protected PlanetCreationTabMixin(Component title) {
        super(title);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cubism$addEditor(CreateWorldScreen parent, CallbackInfo callback) {
        var planets = PlanetCreationScreen.dimensions(parent.getUiState().getSettings());
        if (!planets.isEmpty()) {
            layout.addChild(Button.builder(Component.translatable("cubism.create.planets"),
                button -> Minecraft.getInstance().setScreen(new PlanetCreationScreen(parent, planets))).width(210).build(), 3, 0);
        }
    }
}
