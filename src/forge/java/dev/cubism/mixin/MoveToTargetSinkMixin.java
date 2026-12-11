package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout.Face;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.PlanetMobTargeting;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MoveToTargetSink.class)
public abstract class MoveToTargetSinkMixin {
    @Shadow private @Nullable BlockPos lastTargetPos;

    @Shadow protected abstract void start(ServerLevel level, Mob mob, long time);
    @Shadow private boolean tryComputePath(Mob mob, WalkTarget target, long time) { throw new AssertionError(); }
    @Shadow private boolean reachedTarget(Mob mob, WalkTarget target) { throw new AssertionError(); }
    @Shadow private static boolean isWalkTargetSpectator(WalkTarget target) { throw new AssertionError(); }

    @Unique private @Nullable Face cubism$walkFrame;

    @Redirect(method = "tryComputePath", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/ai/behavior/PositionTracker;currentBlockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos cubism$pathTowardFoldedTarget(PositionTracker tracker, Mob mob, WalkTarget target, long time) {
        return cubism$positionInFrame(mob, tracker);
    }

    @Redirect(method = "reachedTarget", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/entity/ai/behavior/PositionTracker;currentBlockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos cubism$measureFoldedTarget(PositionTracker tracker, Mob mob, WalkTarget target) {
        return cubism$positionInFrame(mob, tracker);
    }

    @Inject(method = "start(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;J)V", at = @At("TAIL"))
    private void cubism$rememberPathFrame(ServerLevel level, Mob mob, long time, CallbackInfo callback) {
        cubism$walkFrame = cubism$face(level, mob);
    }

    @Inject(method = "canStillUse(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;J)Z",
        at = @At("HEAD"), cancellable = true)
    private void cubism$continueAfterTurn(ServerLevel level, Mob mob, long time, CallbackInfoReturnable<Boolean> result) {
        Face face = cubism$face(level, mob);
        if (face == null || cubism$walkFrame == null || face == cubism$walkFrame) return;
        var target = mob.getBrain().getMemory(MemoryModuleType.WALK_TARGET).orElse(null);
        if (target == null || isWalkTargetSpectator(target) || reachedTarget(mob, target)) return;

        // The crossing retires the old path while ground navigation may still be airborne on the new face.
        if (!((PathNavigationAccess)mob.getNavigation()).cubism$canUpdatePath()) {
            result.setReturnValue(true);
        } else if (tryComputePath(mob, target, time)) {
            lastTargetPos = target.getTarget().currentBlockPosition();
            start(level, mob, time);
        }
    }

    @Unique
    private static BlockPos cubism$positionInFrame(Mob mob, PositionTracker tracker) {
        if (tracker instanceof EntityTracker entity) return PlanetMobTargeting.blockInFrame(mob, entity.getEntity());
        var pos = tracker.currentBlockPosition();
        var center = Vec3.atCenterOf(pos);
        var local = PlanetMobTargeting.inFrame(mob, center);
        return local == center ? pos : BlockPos.containing(local);
    }

    @Unique
    private static @Nullable Face cubism$face(ServerLevel level, Mob mob) {
        var layout = PlanetLayouts.of(level);
        return layout == null ? null : layout.region(mob.getBlockX(), mob.getBlockZ());
    }
}
