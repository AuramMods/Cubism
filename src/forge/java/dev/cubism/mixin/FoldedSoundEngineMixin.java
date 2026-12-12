package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(SoundEngine.class)
public abstract class FoldedSoundEngineMixin {
    @Shadow @Final private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;
    @Unique private PlanetLayout cubism$listenerLayout;
    @Unique private Face cubism$listenerFace;
    @Unique private TickableSoundInstance cubism$tickingSound;

    @ModifyVariable(method = "play", at = @At("STORE"), ordinal = 0)
    private Vec3 cubism$initialSoundPosition(Vec3 position, SoundInstance instance) {
        return cubism$heardAt(position, instance);
    }

    @Inject(method = "tickNonPaused", locals = LocalCapture.CAPTURE_FAILHARD, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"))
    private void cubism$rememberMovingSound(CallbackInfo callback, Iterator<?> iterator, TickableSoundInstance sound) {
        cubism$tickingSound = sound;
    }

    @ModifyVariable(method = "tickNonPaused", at = @At("STORE"), ordinal = 0)
    private Vec3 cubism$movingSoundPosition(Vec3 position) {
        var sound = cubism$tickingSound;
        cubism$tickingSound = null;
        return cubism$heardAt(position, sound);
    }

    @Inject(method = "updateSource", at = @At("TAIL"))
    private void cubism$moveExistingSounds(Camera camera, CallbackInfo callback) {
        var level = Minecraft.getInstance().level;
        var layout = level == null || !camera.isInitialized() ? null : PlanetLayouts.of(level);
        var face = cubism$cameraFace(layout, camera);
        if (layout == cubism$listenerLayout && face == cubism$listenerFace) return;
        cubism$listenerLayout = layout;
        cubism$listenerFace = face;

        // A looping sound can outlive the listener's storage face, even when it never ticks.
        instanceToChannel.forEach((sound, handle) -> {
            if (sound.isRelative()) return;
            var origin = new Vec3(sound.getX(), sound.getY(), sound.getZ());
            var position = layout == null ? origin : layout.inFrame(face, origin);
            handle.execute(channel -> channel.setSelfPosition(position));
        });
    }

    @Unique
    private Vec3 cubism$heardAt(Vec3 position, SoundInstance sound) {
        if (sound == null || sound.isRelative()) return position;
        var game = Minecraft.getInstance();
        var camera = game.gameRenderer.getMainCamera();
        var layout = game.level == null || !camera.isInitialized() ? null : PlanetLayouts.of(game.level);
        return layout == null ? position : layout.inFrame(cubism$cameraFace(layout, camera), position);
    }

    @Unique
    private static Face cubism$cameraFace(PlanetLayout layout, Camera camera) {
        var eye = camera.getPosition();
        return layout == null ? null : layout.region(Mth.floor(eye.x), Mth.floor(eye.z));
    }
}
