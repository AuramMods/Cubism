package dev.cubism.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import dev.cubism.client.PlanetLightmaps;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.time.PlanetTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
public abstract class PlanetLightTextureMixin implements PlanetLightmaps.Access {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private NativeImage lightPixels;
    @Shadow @Final private DynamicTexture lightTexture;
    @Shadow private boolean updateLightTexture;
    @Shadow public abstract void updateLightTexture(float partialTick);

    @Unique private final PlanetLightmaps cubism$maps = new PlanetLightmaps();
    @Unique private DynamicTexture cubism$faceOutput;
    @Unique private float cubism$faceDaylight;

    @Override
    public PlanetLightmaps cubism$lightmaps() {
        return cubism$maps;
    }

    // Run the same Forge calculation for each face so brightness and camera effects agree with the camera lightmap.
    @Inject(method = "updateLightTexture", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V", shift = At.Shift.AFTER))
    private void cubism$renderFaces(float partialTick, CallbackInfo ci) {
        if (cubism$faceOutput != null) return;
        var level = minecraft.level;
        var layout = PlanetLayouts.of(level);
        if (layout == null || PlanetLightmaps.usesShaderPack()) {
            cubism$maps.publish(null);
            return;
        }
        float blend = PlanetLightmaps.orbitalBlend(layout, minecraft.gameRenderer.getMainCamera().getPosition());
        if (blend <= 0) {
            cubism$maps.publish(null);
            return;
        }
        float cameraDaylight = level.getSkyDarken(1);
        var sun = PlanetTime.sunDirection(level.getDayTime());
        try {
            for (Face face : Face.values()) {
                if (face == Face.SPACE) break;
                cubism$faceDaylight = Mth.lerp(blend, cameraDaylight, PlanetLightmaps.faceDaylight(level, face, sun));
                cubism$faceOutput = cubism$maps.texture(face);
                updateLightTexture = true;
                updateLightTexture(partialTick);
            }
            cubism$maps.publish(level, lightPixels);
        } finally {
            cubism$faceOutput = null;
            lightTexture.bind();
        }
    }

    @Redirect(method = "updateLightTexture", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientLevel;getSkyDarken(F)F"))
    private float cubism$readDaylight(ClientLevel level, float tick) {
        return cubism$faceOutput == null ? level.getSkyDarken(tick) : cubism$faceDaylight;
    }

    @Redirect(method = "updateLightTexture", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/renderer/LightTexture;lightPixels:Lcom/mojang/blaze3d/platform/NativeImage;"))
    private NativeImage cubism$writePixels(LightTexture owner) {
        return cubism$faceOutput == null ? lightPixels : cubism$faceOutput.getPixels();
    }

    @Redirect(method = "updateLightTexture", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lnet/minecraft/client/renderer/LightTexture;lightTexture:Lnet/minecraft/client/renderer/texture/DynamicTexture;"))
    private DynamicTexture cubism$uploadPixels(LightTexture owner) {
        return cubism$faceOutput == null ? lightTexture : cubism$faceOutput;
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void cubism$closeMaps(CallbackInfo ci) {
        cubism$maps.close();
    }
}
