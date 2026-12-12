package dev.cubism.mixin;

import dev.cubism.cube.PlanetLayout;
import dev.cubism.network.PlanetLayouts;
import dev.cubism.seam.SeamLightStep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.lighting.BlockLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BlockLightEngine.class, SkyLightEngine.class})
@SuppressWarnings("rawtypes")
public abstract class LightSeamMixin extends LightEngine implements SeamLightStep {
    @Unique private PlanetLayout cubism$layout;
    @Unique private boolean cubism$turned;

    private LightSeamMixin() {
        super(null, null);
    }

    @Unique
    private boolean cubism$outside(long node) {
        cubism$layout = chunkSource.getLevel() instanceof Level level ? PlanetLayouts.of(level) : null;
        return cubism$layout != null && cubism$layout.ownerNode(node) != node;
    }

    @Inject(method = "propagateIncrease", at = @At("HEAD"), cancellable = true)
    private void cubism$increase(long node, long entry, int value, CallbackInfo ci) {
        if (cubism$outside(node)) ci.cancel();
    }

    @Inject(method = "propagateDecrease", at = @At("HEAD"), cancellable = true)
    private void cubism$decrease(long node, long entry, CallbackInfo ci) {
        if (cubism$outside(node)) ci.cancel();
    }

    @Redirect(method = {"propagateIncrease", "propagateDecrease"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/core/BlockPos;offset(JLnet/minecraft/core/Direction;)J"))
    private long cubism$neighbor(long node, Direction direction) {
        long next = BlockPos.offset(node, direction);
        long owner = cubism$layout == null ? next : cubism$layout.ownerNode(next);
        cubism$turned = next != owner;
        if (cubism$turned) {
            var from = cubism$layout.region(BlockPos.getX(node), BlockPos.getZ(node));
            var to = cubism$layout.region(BlockPos.getX(owner), BlockPos.getZ(owner));
            if (from == null || to == null) {
                cubism$turned = false;
                return next;
            }
            Vec3 back = to.unrotate(from.rotate(Vec3.atLowerCornerOf(direction.getOpposite().getNormal())));
            cubism$back = Direction.getNearest(back.x, back.y, back.z);
        }
        return owner;
    }

    // After a quarter turn the excluded direction encoded by the caller belongs to the old face.
    @ModifyArg(method = "propagateIncrease", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/lighting/LightEngine$QueueEntry;increaseSkipOneDirection(IZLnet/minecraft/core/Direction;)J"),
        index = 2)
    private Direction cubism$rotateExcluded(Direction excluded) {
        return cubism$turned ? cubism$back : excluded;
    }

    @Unique private Direction cubism$back;

    @ModifyArg(method = "propagateDecrease", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/lighting/LightEngine$QueueEntry;decreaseSkipOneDirection(ILnet/minecraft/core/Direction;)J"),
        index = 1)
    private Direction cubism$decreaseDirection(Direction excluded) {
        return cubism$turned ? cubism$back : excluded;
    }

    @ModifyArg(method = "propagateDecrease", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/lighting/LightEngine$QueueEntry;increaseOnlyOneDirection(IZLnet/minecraft/core/Direction;)J"),
        index = 2)
    private Direction cubism$pullDirection(Direction back) {
        return cubism$turned ? cubism$back : back;
    }

    @Override
    public boolean cubism$turnedStep() {
        return cubism$turned;
    }
}
