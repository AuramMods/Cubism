package dev.cubism.mixin;

import com.github.exopandora.shouldersurfing.api.math.Vec2f;
import dev.cubism.client.PlanetLook;
import dev.cubism.client.ShoulderView;
import dev.cubism.cube.PlanetLayout.Face;
import java.util.function.Function;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Pseudo
@Mixin(targets = "com.github.exopandora.shouldersurfing.client.ShoulderSurfingCamera", remap = false)
public abstract class ShoulderCameraMixin implements ShoulderView {
    @Shadow private Vec2f rotation;
    @Shadow private Vec2f rotationO;
    @Shadow private Vec2f renderRotation;
    @Shadow private Vec2f rotationOffset;
    @Shadow private Vec2f rotationOffsetO;
    @Shadow private float lastMovedYRot;

    @Override
    public Runnable cubism$saveTurn(Face from, Face to) {
        // The teleport hook resets free look and changes rotation before renderRotation catches up.
        var heading = rotation;
        var offset = rotationOffset;
        var previousOffset = rotationOffsetO;
        return () -> {
            rotation = heading;
            rotationOffset = offset;
            rotationOffsetO = previousOffset;
            ShoulderView.cross(from, to);
        };
    }

    @Override
    public void cubism$rotate(Function<Vec3, Vector3d> transform) {
        // The decoupled shoulder camera owns a heading independent of the player's body.
        float yaw = rotation.y();
        rotation = cubism$transform(rotation, transform);
        rotationO = cubism$transform(rotationO, transform);
        renderRotation = cubism$transform(renderRotation, transform);
        lastMovedYRot += rotation.y() - yaw;
    }

    @Unique
    private static Vec2f cubism$transform(Vec2f angles, Function<Vec3, Vector3d> transform) {
        var look = transform.apply(PlanetLook.look(angles.y(), angles.x()));
        return new Vec2f(PlanetLook.pitch(look), PlanetLook.yaw(look, angles.y()));
    }

    @ModifyArgs(method = "turn", at = @At(value = "INVOKE", target =
        "Lcom/github/exopandora/shouldersurfing/client/EventHooks;setupCameraRotation(Lnet/minecraft/client/player/LocalPlayer;"
        + "Lcom/github/exopandora/shouldersurfing/api/math/Vec2f;Lcom/github/exopandora/shouldersurfing/api/math/Vec2f;"
        + "Lcom/github/exopandora/shouldersurfing/api/math/Vec2f;Lcom/github/exopandora/shouldersurfing/api/math/Vec2f;)"
        + "Lcom/github/exopandora/shouldersurfing/api/math/Vec2f;"))
    private void cubism$turn(Args args) {
        Vec2f old = args.get(2);
        Vec2f delta = args.get(4);
        var look = PlanetLook.shoulderTurn(args.get(0), old.y(), old.x(), delta.y(), delta.x());
        if (look != null) args.set(1, new Vec2f(PlanetLook.pitch(look), PlanetLook.yaw(look, old.y())));
    }
}
