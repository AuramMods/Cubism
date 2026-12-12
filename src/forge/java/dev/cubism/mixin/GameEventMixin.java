package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventDispatcher;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class GameEventMixin {
    @Shadow @Final private GameEventDispatcher gameEventDispatcher;

    @Inject(method = "gameEvent(Lnet/minecraft/world/level/gameevent/GameEvent;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gameevent/GameEventDispatcher;post(Lnet/minecraft/world/level/gameevent/GameEvent;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V", shift = At.Shift.AFTER))
    private void cubism$notifyAcrossFaces(GameEvent event, Vec3 position, GameEvent.Context context, CallbackInfo callback) {
        var layout = PlanetLayouts.of((ServerLevel)(Object)this);
        if (layout == null) return;
        var from = layout.region(Mth.floor(position.x), Mth.floor(position.z));
        if (from == null || from == Face.SPACE) return;
        var cube = layout.toCube(from, position);
        var local = from.unrotate(cube);
        // The boundary plane has an unnormalized normal of length sqrt(2).
        double reach = (event.getNotificationRadius() + 1) * Math.sqrt(2);
        if (local.y - Math.max(Math.abs(local.x), Math.abs(local.z)) > reach) return;
        for (Face face : Face.values()) {
            if (face == from || face == Face.SPACE) continue;
            var projected = face.unrotate(cube);
            if (Math.max(Math.abs(projected.x), Math.abs(projected.z)) - projected.y > reach) continue;
            var shown = layout.toStorage(face, cube);
            if (layout.region(Mth.floor(shown.x), Mth.floor(shown.z)) == face)
                gameEventDispatcher.post(event, shown, context);
        }
    }
}
